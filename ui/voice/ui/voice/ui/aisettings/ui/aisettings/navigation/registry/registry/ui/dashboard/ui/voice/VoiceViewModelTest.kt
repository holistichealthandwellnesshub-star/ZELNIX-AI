    @Test
    fun stopIfActiveCancelsARunningTurn() {
        stt.onListen = { awaitCancellation() }
        val vm = vm()
        vm.startTurn()
        assertEquals(VoiceMode.SINGLE, vm.uiState.value.mode)

        vm.stopIfActive()

        assertEquals(VoiceMode.NONE, vm.uiState.value.mode)
        assertEquals(VoiceState.IDLE, vm.uiState.value.voiceState)
    }

    @Test
    fun stopIfActiveDoesNothingWhenIdle() {
        val vm = vm()

        vm.stopIfActive()

        assertEquals(0, tts.stopCalls)
        assertEquals(VoiceMode.NONE, vm.uiState.value.mode)
    }
