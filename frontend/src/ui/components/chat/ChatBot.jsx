import React, { useEffect, useLayoutEffect, useRef, useState } from 'react';
import API from '../../../api/endpoints.js';

function buildVisibleNodes(nodes, selectedNodeId) {
    if (!selectedNodeId) {
        return nodes;
    }

    const nodeById = {};
    nodes.forEach((node) => {
        nodeById[node.nodeId] = node;
    });

    const path = [];
    let currentNode = nodeById[selectedNodeId] || null;

    while (currentNode) {
        path.push(currentNode);
        currentNode = currentNode.parentNodeId ? nodeById[currentNode.parentNodeId] : null;
    }

    return path.reverse();
}

function buildMessages(nodes) {
    return nodes.flatMap((node) => {
        const messages = [
            {
                id: `user-${node.nodeId}`,
                nodeId: node.nodeId,
                origin: 'user',
                message: node.userMessage,
                timeStamp: node.createdAt
            }
        ];

        if (node.status === 'completed' && node.assistantMessage) {
            messages.push({
                id: `assistant-${node.nodeId}`,
                nodeId: node.nodeId,
                origin: 'assistant',
                message: node.assistantMessage,
                timeStamp: node.assistantCreatedAt || node.createdAt
            });
        }

        if (node.status === 'pending') {
            messages.push({
                id: `assistant-pending-${node.nodeId}`,
                nodeId: node.nodeId,
                origin: 'assistant',
                message: 'Thinking...',
                timeStamp: node.createdAt
            });
        }

        if (node.status === 'failed') {
            messages.push({
                id: `assistant-failed-${node.nodeId}`,
                nodeId: node.nodeId,
                origin: 'assistant',
                message: 'The assistant response failed for this node.',
                timeStamp: node.createdAt
            });
        }

        return messages;
    });
}

function ChatBot({ selectedChatPoint, onChatPointChange, onWorkspaceRefresh }) {
    const [sessionData, setSessionData] = useState(null);
    const [newMessage, setNewMessage] = useState('');
    const [loading, setLoading] = useState(false);
    const [sending, setSending] = useState(false);
    const messagesEndRef = useRef(null);
    const messagesContainerRef = useRef(null);
    const selectedSessionId = selectedChatPoint?.sessionId ?? null;
    const selectedNodeId = selectedChatPoint?.nodeId ?? null;

    const visibleNodes = buildVisibleNodes(sessionData?.nodes || [], selectedNodeId);
    const messages = buildMessages(visibleNodes);
    const latestNode = sessionData?.nodes?.length ? sessionData.nodes[sessionData.nodes.length - 1] : null;
    const selectedTailNode = visibleNodes.length ? visibleNodes[visibleNodes.length - 1] : null;
    const isHistoricalSelection = Boolean(selectedNodeId && latestNode?.nodeId && selectedNodeId !== latestNode.nodeId);

    useEffect(() => {
        if (selectedSessionId) {
            fetchSession(selectedSessionId).then(() => {
                setTimeout(scrollToBottom, 100);
            });
        } else {
            setSessionData(null);
        }
    }, [selectedSessionId]);

    useEffect(() => {
        if (selectedSessionId) {
            requestAnimationFrame(() => {
                scrollToBottom(false);
            });
        }
    }, [selectedNodeId, selectedSessionId]);

    const scrollToBottom = (smooth = true) => {
        if (messagesContainerRef.current) {
            messagesContainerRef.current.scrollTop = messagesContainerRef.current.scrollHeight;
        } else {
            messagesEndRef.current?.scrollIntoView({ behavior: smooth ? 'smooth' : 'auto', block: 'end' });
        }
    };

    useLayoutEffect(() => {
        if (sending) {
            scrollToBottom(false);
        }
    }, [messages, sending]);

    const fetchSession = async (sessionId) => {
        setLoading(true);

        try {
            const response = await API.chatSessions.getSession(sessionId);
            setSessionData(response);
            return response;
        } catch (error) {
            console.error('Error fetching chat session:', error);
            setSessionData(null);
            return null;
        } finally {
            setLoading(false);
        }
    };

    const updateSelectionToLatestNode = (session) => {
        const nextTailNode = session?.nodes?.length ? session.nodes[session.nodes.length - 1] : null;

        onChatPointChange?.({
            sessionId: session?.sessionId,
            rootSessionId: session?.rootSessionId ?? session?.sessionId,
            nodeId: nextTailNode?.nodeId ?? null,
            nodeSessionId: nextTailNode?.sessionId ?? null
        });
    };

    const handleSendMessage = async (e) => {
        e.preventDefault();
        if (!newMessage.trim() || !selectedSessionId || sending) return;

        if (isHistoricalSelection && selectedTailNode?.status !== 'completed') {
            return;
        }

        setSending(true);
        const trimmedMessage = newMessage.trim();

        try {
            let targetSessionId = selectedSessionId;

            if (isHistoricalSelection) {
                const branchParentSessionId = selectedChatPoint.nodeSessionId ?? selectedSessionId;
                const branch = await API.chatSessions.createBranch(branchParentSessionId, {
                    sourceNodeId: selectedNodeId
                });
                targetSessionId = branch.sessionId;
            }

            await API.chatSessions.sendMessage({
                message: trimmedMessage,
                chatSessionId: targetSessionId
            });

            setNewMessage('');
            const refreshedSession = await fetchSession(targetSessionId);
            if (refreshedSession) {
                const nextSelection = {
                    sessionId: refreshedSession.sessionId,
                    rootSessionId: refreshedSession.rootSessionId ?? refreshedSession.sessionId,
                    nodeId: refreshedSession.nodes?.length ? refreshedSession.nodes[refreshedSession.nodes.length - 1].nodeId : null,
                    nodeSessionId: refreshedSession.nodes?.length ? refreshedSession.nodes[refreshedSession.nodes.length - 1].sessionId : null
                };
                updateSelectionToLatestNode(refreshedSession);
                await onWorkspaceRefresh?.(nextSelection);
            }
        } catch (error) {
            console.error('Error sending message:', error);
        } finally {
            setSending(false);
        }
    };

    const formatTimestamp = (timestamp) => {
        if (!timestamp) {
            return '';
        }

        return new Date(timestamp).toLocaleTimeString([], {
            hour: '2-digit',
            minute: '2-digit'
        });
    };

    if (!selectedChatPoint?.sessionId) {
        return (
            <div className="flex h-full w-[40rem] min-w-[24rem] max-w-[42rem] items-center justify-center border-l border-slate-800 bg-slate-900">
                <div className="text-center text-slate-400">
                    <div className="text-6xl mb-4">💬</div>
                    <h2 className="text-xl font-semibold mb-2">No chat session selected</h2>
                    <p>Select a node from the playground to open its conversation path</p>
                </div>
            </div>
        );
    }

    return (
        <div className="flex h-full w-[40rem] min-w-[24rem] max-w-[42rem] flex-col border-l border-slate-800 bg-slate-900">
            <div className="border-b border-slate-800 px-6 py-3 text-sm text-slate-300">
                {isHistoricalSelection ? 'Viewing history up to the selected node' : 'Viewing latest session state'}
            </div>

            <div ref={messagesContainerRef} className="flex-1 space-y-4 overflow-y-auto px-6 py-4">
                {messages.length === 0 ? (
                    <div className="text-center text-slate-500">
                        No nodes yet. Start the conversation!
                    </div>
                ) : (
                    messages.map((message) => (
                        <div
                            key={message.id}
                            className={`flex ${message.origin === 'user' ? 'justify-end' : 'justify-start'}`}
                        >
                            <div
                                className={`max-w-xs lg:max-w-md px-4 py-2 rounded-lg ${
                                    message.origin === 'user'
                                        ? 'rounded-br-none bg-cyan-500 text-white'
                                        : 'rounded-bl-none bg-slate-800 text-slate-100'
                                }`}
                            >
                                <p className="text-sm">{message.message}</p>
                                <p className={`text-xs mt-1 ${
                                    message.origin === 'user'
                                        ? 'text-cyan-50/80'
                                        : 'text-slate-400'
                                }`}>
                                    {formatTimestamp(message.timeStamp)}
                                </p>
                            </div>
                        </div>
                    ))
                )}
                <div ref={messagesEndRef} />
                {loading && (
                    <div className="sr-only">Loading messages...</div>
                )}
            </div>

            <div className="flex-shrink-0 border-t border-slate-800 px-6 py-4">
                <form onSubmit={handleSendMessage} className="flex space-x-4">
                    <input
                        type="text"
                        value={newMessage}
                        onChange={(e) => setNewMessage(e.target.value)}
                        placeholder={isHistoricalSelection ? 'Send to create a new branch from this node...' : 'Type your message...'}
                        disabled={sending}
                        className="flex-1 rounded-lg border border-slate-700 bg-slate-950 px-4 py-2 text-slate-100 focus:outline-none focus:ring-2 focus:ring-cyan-500 disabled:opacity-50"
                    />
                    <button
                        type="submit"
                        disabled={!newMessage.trim() || sending}
                        className="rounded-lg bg-cyan-500 px-6 py-2 text-white hover:bg-cyan-400 focus:outline-none focus:ring-2 focus:ring-cyan-500 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {sending ? 'Sending...' : 'Send'}
                    </button>
                </form>
            </div>
        </div>
    );
}

export default ChatBot;
