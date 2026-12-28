package cz.kuclab.hertzchat.ui.chatlist

/** Stable id used only as a UI label for the Gerin conversation rows. */
const val GERIN_CONTACT_ID = "assistant:gerin"

internal fun isGerinContactId(contactId: String): Boolean = contactId == GERIN_CONTACT_ID
