package com.megacrit.cardcrawl.helpers;

import com.megacrit.cardcrawl.cards.AbstractCard;

public class CardLibrary {
    public static AbstractCard getCopy(String key) { return new AbstractCard(); }
    public static AbstractCard getCopy(String key, int upgradeTime, int misc) { return new AbstractCard(); }
}
