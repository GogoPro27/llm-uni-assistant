package com.finki.ukim.mk.backend.service.domain.impl;

import com.finki.ukim.mk.backend.database.model.ChatNode;
import com.finki.ukim.mk.backend.database.model.ChatSession;
import com.finki.ukim.mk.backend.database.model.LlmControl;
import com.finki.ukim.mk.backend.database.model.ProfessorGroupSubject;
import com.finki.ukim.mk.backend.factory.RagAdvisorFactory;
import com.finki.ukim.mk.backend.service.domain.LlmService;
import com.finki.ukim.mk.backend.util.LlmParametersUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class LlmServiceImpl implements LlmService {
  private final Map<String, ChatClient> chatClients;
  private final RagAdvisorFactory advisorFactory;

  @Override
  public String generateAssistantMessage(ChatSession session, List<ChatNode> transcriptNodes) {

    ProfessorGroupSubject groupSubject = session.getEnrollment().getGroupSubject();
    LlmControl llmControl = groupSubject.getLlmControl();
    assert llmControl != null;

    List<Message> flattenedMessages = flattenTranscript(transcriptNodes);
    List<Message> messagesToSend = truncateMessagesToMemorySize(flattenedMessages, llmControl.getMemoryWindowSize());

    if (llmControl.getInstructions() != null && !llmControl.getInstructions().isBlank()) {
      SystemMessage systemMessage = new SystemMessage(llmControl.getInstructions());
      messagesToSend.addFirst(systemMessage);
    }

    ChatOptions options = createOptionsAtRuntime(llmControl);
    Prompt prompt = new Prompt(messagesToSend, options);

    boolean allowEmptyContext = !llmControl.isStrictRag();
    RetrievalAugmentationAdvisor ragAdvisor = advisorFactory.build(llmControl.getTopK(), llmControl.getSimilarityThreshold(), allowEmptyContext, llmControl.isRelaxedAnswers());

    Filter.Expression groupIdFilter = new FilterExpressionBuilder()
      .eq("group_id", String.valueOf(groupSubject.getId()))
      .build();

    ChatResponse chatResponse = chatClients.get(llmControl.getLlmProvider())
      .prompt(prompt)
      .advisors(ragAdvisor)
      .advisors(a -> a.param(VectorStoreDocumentRetriever.FILTER_EXPRESSION, groupIdFilter))
      .call()
      .chatResponse();

    assert chatResponse != null;
    return chatResponse.getResult().getOutput().getText();
  }

  private List<Message> flattenTranscript(List<ChatNode> transcriptNodes) {
    List<Message> flattenedMessages = new ArrayList<>();
    for (ChatNode node : transcriptNodes) {
      flattenedMessages.add(new UserMessage(node.getUserMessage()));
      if (node.getAssistantMessage() != null && !node.getAssistantMessage().isBlank()) {
        flattenedMessages.add(new AssistantMessage(node.getAssistantMessage()));
      }
    }
    return flattenedMessages;
  }

  private List<Message> truncateMessagesToMemorySize(List<Message> messages, Integer memorySize) {
    if (memorySize == null || memorySize <= 0 || messages.size() <= memorySize) {
      return new ArrayList<>(messages);
    }
    return new ArrayList<>(messages.subList(messages.size() - memorySize, messages.size()));
  }

  private ChatOptions createOptionsAtRuntime(LlmControl llmControl) {
    ChatOptions.Builder builder = ChatOptions.builder();

    if (llmControl != null) {
      if (llmControl.getModelName() != null) {
        builder.model(llmControl.getModelName());
      }

      if (llmControl.getParams() != null) {
        Map<String, Object> paramsMap = LlmParametersUtils.deserialize(llmControl.getParams());

        LlmParametersUtils.getDoubleParameter(paramsMap, "temperature")
          .ifPresent(builder::temperature);

        LlmParametersUtils.getIntParameter(paramsMap, "maxTokens")
          .ifPresent(builder::maxTokens);
      }
    }

    return builder.build();
  }
}
