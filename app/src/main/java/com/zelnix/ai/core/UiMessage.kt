package com.zelnix.ai.core

enum class MessageKind { SUCCESS, ERROR, WARNING, INFO }

/** A message for the screen. Never contains an API key. */
data class UiMessage(val text: String, val kind: MessageKind)
