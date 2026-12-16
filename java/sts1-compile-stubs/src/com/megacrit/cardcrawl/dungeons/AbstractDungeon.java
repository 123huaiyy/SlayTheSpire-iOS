package com.megacrit.cardcrawl.dungeons;

import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import java.util.ArrayList;

public class AbstractDungeon {
    public static AbstractPlayer player;
    public static Object actionManager;
    public static boolean isScreenUp;
    public static AbstractRoom getCurrRoom() { return new AbstractRoom(); }
    public static MonsterGroupStub getMonsters() { return new MonsterGroupStub(); }
    public static class MonsterGroupStub {
        public ArrayList<com.megacrit.cardcrawl.monsters.AbstractMonster> monsters = new ArrayList<>();
    }
}
