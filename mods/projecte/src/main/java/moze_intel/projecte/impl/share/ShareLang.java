/*
 * ProjectE 1.19.2 port - shared transmutation knowledge (not upstream).
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package moze_intel.projecte.impl.share;

import moze_intel.projecte.utils.text.ILangEntry;

/**
 * The {@code /projecte share} messages, in {@code assets/projecte/lang/en_us.json}.
 */
public enum ShareLang implements ILangEntry {
	ACCEPT_BUTTON("invite.accept_button"),
	ACCEPT_HOVER("invite.accept_hover"),
	DENY_BUTTON("invite.deny_button"),
	DENY_HOVER("invite.deny_hover"),
	INVITE_SENT("invite.sent"),
	INVITE_RECEIVED("invite.received"),
	INVITE_SELF("invite.self"),
	INVITE_ALREADY_MEMBER("invite.already_member"),
	INVITE_TARGET_IN_GROUP("invite.target_in_group"),
	INVITE_NOT_OWNER("invite.not_owner"),
	INVITE_NONE("invite.none"),
	INVITE_NONE_FROM("invite.none_from"),
	INVITE_AMBIGUOUS("invite.ambiguous"),
	INVITE_EXPIRED("invite.expired"),
	INVITE_OWNER_OFFLINE("invite.owner_offline"),
	INVITE_OWNER_UNAVAILABLE("invite.owner_unavailable"),
	ACCEPT_IN_GROUP("accept.in_group"),
	ACCEPT_JOINED("accept.joined"),
	ACCEPT_MEMBER_JOINED("accept.member_joined"),
	DENY_DENIED("deny.denied"),
	DENY_NOTIFY("deny.notify"),
	REMOVE_NOT_OWNER("remove.not_owner"),
	REMOVE_NOT_MEMBER("remove.not_member"),
	REMOVE_SELF("remove.self"),
	REMOVE_SUCCESS("remove.success"),
	REMOVE_NOTIFY("remove.notify"),
	NOT_IN_GROUP("not_in_group"),
	LEAVE_SUCCESS("leave.success"),
	LEAVE_NOTIFY("leave.notify"),
	DISBAND_NOT_OWNER("disband.not_owner"),
	DISBAND_SUCCESS("disband.success"),
	DISBAND_NOTIFY("disband.notify"),
	DISSOLVED("dissolved"),
	PENDING_APPLIED("pending.applied"),
	PENDING_APPLIED_EMC("pending.applied_emc"),
	LIST_HEADER("list.header"),
	LIST_OWNER("list.owner"),
	LIST_MEMBER("list.member"),
	LIST_ONLINE("list.online"),
	LIST_OFFLINE("list.offline"),
	LIST_INVITES_OUT("list.invites_out"),
	LIST_INVITES_IN("list.invites_in");

	private final String key;

	ShareLang(String path) {
		this.key = "command.projecte.share." + path;
	}

	@Override
	public String getTranslationKey() {
		return key;
	}
}
