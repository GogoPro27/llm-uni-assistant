package com.finki.ukim.mk.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageRequestDto {
  @NotNull
  @NotBlank
  private String message;
  @NotNull
  @Positive
  private Long chatSessionId;
}
