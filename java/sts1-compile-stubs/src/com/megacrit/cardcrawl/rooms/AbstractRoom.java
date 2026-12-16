package com.megacrit.cardcrawl.rooms;

public class AbstractRoom {
    public enum RoomPhase { COMBAT, EVENT, COMPLETE, INCOMPLETE }
    public RoomPhase phase = RoomPhase.COMBAT;
}
