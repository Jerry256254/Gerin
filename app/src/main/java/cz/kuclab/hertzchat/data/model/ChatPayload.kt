package cz.kuclab.hertzchat.data.model

/** Attachment kinds still used by the Gerin chat composer and message bubbles. */
enum class PayloadKind { TEXT, IMAGE, VIDEO, VOICE, FILE, AVATAR, DELIVERED_ACK, READ_ACK, TYPING, PING, GROUP_INVITE, GROUP_ROSTER_UPDATE, GROUP_DELETE, PROFILE_UPDATE, PROFILE_REQUEST, CALL_OFFER, CALL_ANSWER, CALL_REJECT, CALL_HANGUP, CALL_AUDIO }
