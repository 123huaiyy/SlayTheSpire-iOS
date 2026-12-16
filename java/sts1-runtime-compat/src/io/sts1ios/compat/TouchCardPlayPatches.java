package io.sts1ios.compat;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch2;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.input.InputHelper;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Enhances StS1 touch card play on iPhone/iPad:
 * - Syncs Settings.isTouchScreen / TOUCHSCREEN_ENABLED with SwiftUI "点按抬牌" toggle.
 * - Supports configurable lift height (0..100%) and re-tap behavior (release / play / none).
 * - Optionally hides monster intent tooltip overlays while dragging/targeting a card.
 */
public final class TouchCardPlayPatches {
    public enum RetapAction {
        RELEASE,
        PLAY,
        NONE;

        public static RetapAction fromProperty() {
            String raw = System.getProperty("sts1.touch.card_retap_action", "release");
            if (raw == null) return RELEASE;
            String norm = raw.trim().toLowerCase();
            if ("play".equals(norm)) return PLAY;
            if ("none".equals(norm)) return NONE;
            return RELEASE;
        }
    }

    private static volatile Field inspectCountField;
    private static volatile Field arrowXField;
    private static volatile Field arrowYField;
    private static volatile Method playCardMethod;
    private static boolean reflectionFailed = false;

    private static AbstractCard lastInspectedCard = null;

    private TouchCardPlayPatches() {}

    public static float computeLiftedTargetY(float baseY, int liftPct, float scale) {
        int clamped = Math.max(0, Math.min(100, liftPct));
        // 35% -> ~260 * scale (matching StS1 mobile ergonomics); 100% -> 390 * scale.
        float extraLift = ((clamped - 35) / 65.0f) * (130.0f * scale);
        return Math.max(baseY + extraLift, 110.0f * scale);
    }

    public static boolean shouldHideEnemyIntent(AbstractPlayer player) {
        if (!StS1CompatMod.readBoolProp("sts1.touch.hide_enemy_intent", true)) {
            return false;
        }
        return player != null && (player.isDraggingCard || player.inSingleTargetMode);
    }

    private static void ensureReflection() {
        if (inspectCountField != null || reflectionFailed) {
            return;
        }
        try {
            Field fCount = AbstractPlayer.class.getDeclaredField("touchscreenInspectCount");
            fCount.setAccessible(true);
            Field fAX = AbstractPlayer.class.getDeclaredField("arrowX");
            fAX.setAccessible(true);
            Field fAY = AbstractPlayer.class.getDeclaredField("arrowY");
            fAY.setAccessible(true);
            Method mPlay = AbstractPlayer.class.getDeclaredMethod("playCard");
            mPlay.setAccessible(true);

            inspectCountField = fCount;
            arrowXField = fAX;
            arrowYField = fAY;
            playCardMethod = mPlay;
        } catch (Throwable ignored) {
            reflectionFailed = true;
        }
    }

    public static int getInspectCount(AbstractPlayer player) {
        if (player == null) return 0;
        ensureReflection();
        if (inspectCountField == null) return 0;
        try {
            return inspectCountField.getInt(player);
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static void setInspectCount(AbstractPlayer player, int count) {
        if (player == null) return;
        ensureReflection();
        if (inspectCountField == null) return;
        try {
            inspectCountField.setInt(player, count);
        } catch (Throwable ignored) {
        }
    }

    @SpirePatch2(
            clz = Settings.class,
            method = "initializeGamePref",
            optional = true
    )
    public static class SyncTouchSettingPatch {
        public static void Postfix() {
            StS1CompatMod.applyInitialRuntimeSettings();
        }
    }

    @SpirePatch2(
            clz = AbstractMonster.class,
            method = "renderTip"
    )
    public static class HideIntentDuringCardAimPatch {
        public static SpireReturn<Void> Prefix(AbstractMonster __instance, SpriteBatch sb) {
            if (shouldHideEnemyIntent(AbstractDungeon.player)) {
                return SpireReturn.Return();
            }
            return SpireReturn.Continue();
        }
    }

    @SpirePatch2(
            clz = AbstractPlayer.class,
            method = "clickAndDragCards"
    )
    public static class TapToLiftPatch {
        public static SpireReturn<Boolean> Prefix(AbstractPlayer __instance) {
            StS1CompatMod.applyInitialRuntimeSettings();
            if (!Settings.isTouchScreen || Settings.isControllerMode) {
                lastInspectedCard = null;
                return SpireReturn.Continue();
            }

            AbstractCard hovered = __instance.hoveredCard;
            int inspectCount = getInspectCount(__instance);

            if (hovered == null) {
                lastInspectedCard = null;
                return SpireReturn.Continue();
            }

            // Detect user re-tapping the currently lifted card while NOT in drop zone.
            if (!__instance.isDraggingCard
                    && !__instance.inSingleTargetMode
                    && !__instance.isHoveringDropZone
                    && InputHelper.justReleasedClickLeft
                    && inspectCount >= 1
                    && hovered == lastInspectedCard) {
                RetapAction action = RetapAction.fromProperty();
                if (action == RetapAction.NONE) {
                    // Keep the card hovered/lifted; swallow re-tap release.
                    setInspectCount(__instance, 1);
                    return SpireReturn.Return(true);
                }
                if (action == RetapAction.PLAY) {
                    if (hovered.hasEnoughEnergy() && hovered.canUse(__instance, null)) {
                        if (hovered.target == AbstractCard.CardTarget.ENEMY
                                || hovered.target == AbstractCard.CardTarget.SELF_AND_ENEMY) {
                            __instance.inSingleTargetMode = true;
                            __instance.isDraggingCard = false;
                            ensureReflection();
                            try {
                                if (arrowXField != null) arrowXField.setFloat(__instance, InputHelper.mX);
                                if (arrowYField != null) arrowYField.setFloat(__instance, InputHelper.mY);
                            } catch (Throwable ignored) {
                            }
                            hovered.untip();
                            __instance.hand.refreshHandLayout();
                            hovered.target_y = computeLiftedTargetY(260.0f * Settings.scale,
                                    StS1CompatMod.readIntProp("sts1.touch.card_lift_pct", 35, 0, 100),
                                    Settings.scale);
                            hovered.target_x = Settings.WIDTH / 2.0f;
                            hovered.targetDrawScale = 1.0f;
                            return SpireReturn.Return(true);
                        } else if (playCardMethod != null) {
                            try {
                                playCardMethod.invoke(__instance);
                                lastInspectedCard = null;
                                return SpireReturn.Return(true);
                            } catch (Throwable ignored) {
                            }
                        }
                    }
                }
                // RetapAction.RELEASE falls through to vanilla inspectCount++ release logic.
            }

            return SpireReturn.Continue();
        }

        public static void Postfix(AbstractPlayer __instance, boolean __result) {
            if (!Settings.isTouchScreen || Settings.isControllerMode) {
                return;
            }
            AbstractCard hovered = __instance.hoveredCard;
            int inspectCount = getInspectCount(__instance);
            if (hovered != null && inspectCount >= 1 && !__instance.isDraggingCard) {
                lastInspectedCard = hovered;
                int liftPct = StS1CompatMod.readIntProp("sts1.touch.card_lift_pct", 35, 0, 100);
                if (liftPct != 35) {
                    hovered.target_y = computeLiftedTargetY(hovered.target_y, liftPct, Settings.scale);
                }
            } else if (hovered == null) {
                lastInspectedCard = null;
            }
        }
    }
}
