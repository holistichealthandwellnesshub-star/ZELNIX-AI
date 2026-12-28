package com.zelnix.ai.domain.automation

class ActionRegistry(actions: List<AutomationAction>) {

    val all: List<AutomationAction> = actions.toList()

    private val byId: Map<String, AutomationAction>

    init {
        val ids = all.map { it.spec.id }
        require(ids.toSet().size == ids.size) { "Duplicate action ids" }
        byId = all.associateBy { it.spec.id }
    }

    val specs: List<ActionSpec> get() = all.map { it.spec }

    fun find(id: String): AutomationAction? = byId[id]

    fun byCategory(): Map<ActionCategory, List<AutomationAction>> = all.groupBy { it.spec.category }
}
