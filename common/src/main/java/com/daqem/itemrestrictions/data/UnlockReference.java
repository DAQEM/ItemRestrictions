package com.daqem.itemrestrictions.data;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A visible way to lift a restriction. The kind selects a client opener, e.g. questlines:quest. */
public record UnlockReference(Identifier kind, Identifier id, Component title) {}
