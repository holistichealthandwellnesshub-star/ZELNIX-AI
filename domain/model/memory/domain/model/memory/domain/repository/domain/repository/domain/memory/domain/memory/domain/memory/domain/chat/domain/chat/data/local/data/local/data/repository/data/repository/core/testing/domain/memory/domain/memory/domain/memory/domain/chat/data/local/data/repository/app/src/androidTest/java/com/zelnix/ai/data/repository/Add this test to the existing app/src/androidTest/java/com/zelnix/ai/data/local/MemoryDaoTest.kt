    @Test
    fun countSameIsCaseInsensitiveAndScoped() = runBlocking<Unit> {
        val chat = newChat()
        dao.insert(memory("Likes Tea", 1))
        dao.insert(memory("likes tea", 2, chatId = chat))

        assertEquals(1, dao.countSame(owner, "likes tea", null))
        assertEquals(1, dao.countSame(owner, "LIKES TEA", chat))
        assertEquals(0, dao.countSame(guest, "likes tea", null))
        assertEquals(0, dao.countSame(owner, "something else", null))
    }
