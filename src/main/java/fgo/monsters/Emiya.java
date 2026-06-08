package fgo.monsters;

import static fgo.FGOMod.makeID;
import static fgo.FGOMod.vfxPath;
import static fgo.utils.ModHelper.addToBotAbstract;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.ClearCardQueueAction;
import com.megacrit.cardcrawl.actions.animations.AnimateSlowAttackAction;
import com.megacrit.cardcrawl.actions.animations.VFXAction;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.actions.common.HealAction;
import com.megacrit.cardcrawl.actions.common.SetMoveAction;
import com.megacrit.cardcrawl.actions.unique.CanLoseAction;
import com.megacrit.cardcrawl.actions.utility.SFXAction;
import com.megacrit.cardcrawl.actions.utility.WaitAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.CardHelper;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.localization.MonsterStrings;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.AbstractPower;
import com.megacrit.cardcrawl.powers.EntanglePower;
import com.megacrit.cardcrawl.powers.StrengthPower;
import com.megacrit.cardcrawl.powers.VulnerablePower;
import com.megacrit.cardcrawl.powers.WeakPower;
import com.megacrit.cardcrawl.relics.AbstractRelic;
import com.megacrit.cardcrawl.vfx.FadeWipeParticle;
import com.megacrit.cardcrawl.vfx.cardManip.ShowCardBrieflyEffect;

import fgo.FGOMod;
import fgo.cards.noblecards.Unlimited;
import fgo.characters.Master;
import fgo.effects.ChangeSceneEffect;
import fgo.powers.monster.MindEyePower;
import fgo.powers.monster.UnlimitedBladeWorksPower;
import fgo.ui.panels.NobleDeckCards;
import fgo.utils.ModHelper;
import fgo.utils.Sounds;

public class Emiya extends BaseMonster {
    public static final String ID = makeID(Emiya.class.getSimpleName());
    public static final String IMG = FGOMod.monsterPath("emiya");
    public static final String IMG2 = FGOMod.monsterPath("emiya_Ver2_Stage3");
    private static final MonsterStrings monsterStrings = CardCrawlGame.languagePack.getMonsterStrings(ID);
    public static final String NAME = monsterStrings.NAME;
    public static final String[] MOVES = monsterStrings.MOVES;
    public static final String[] DIALOG = monsterStrings.DIALOG;

    private static final byte CALADBOLG = 0;
    private static final byte KANSHOU = 1;
    private static final byte REBIRTH = 2;
    private static final byte PROJECTION = 3;
    private static final byte CLADDING = 4;
    private static final byte CRANE_WING = 5;
    private static final byte CALADBOLG_BURST = 6;

    private static final int BASE_HP = 80;
    private static final int A9_HP = 84;
    private static final int BASE_HP_P2 = 84;
    private static final int A9_HP_P2 = 90;

    private int moveCount = 0;
    private boolean form1 = true;
    private boolean firstTurn = true;
    private boolean secondTurn = true;
    private boolean thirdTurn = true;
    private boolean halfDead = false;

    public Emiya() {
        this(0.0f, 0.0f);
    }

    public Emiya(float x, float y) {
        super(NAME, ID, BASE_HP, 0.0f, 0.0f, 320.0f, 320.0f, IMG, x, y);
        setHp(ModHelper.moreHPAscension(type) ? A9_HP : BASE_HP);
        bgm = "BOSS_BEYOND";

        final int caladbolgDmg = getDamage(16, 21);
        final int kanshouDmg = getDamage(3, 4);
        final int claddingBlock = getDamage(21, 28);
        final int projectionDmg = getDamage(1, 1);
        final int projectionHits = ModHelper.moreDamageAscension(type) ? 16 : 12;
        final int burstDmg = getDamage(20, 24);
        final int craneDmg = getDamage(5, 6);

        // Phase 1: Caladbolg II - 21(24) damage + 2 Weak + 1 Entangle
        addMoveA(Intent.ATTACK_DEBUFF, caladbolgDmg, mi -> {
            shout(CALADBOLG, Sounds.Sokoda);
            attack(mi, AbstractGameAction.AttackEffect.SMASH);
            addToBot(new ApplyPowerAction(p, this, new WeakPower(p, 2, true)));
            addToBot(new ApplyPowerAction(p, this, new EntanglePower(p)));
        });
        // Phase 1: Kanshou & Bakuya - 3(4)x4 hits, each hit applies 1 Vulnerable
        addMoveA(Intent.ATTACK, kanshouDmg, 4, mi -> {
            shout(KANSHOU, Sounds.Kanshou);
            addToBot(new AnimateSlowAttackAction(this));
            for (int i = 0; i < mi.damageTimeSupplier.get(); i++) {
                Boolean causeDmg = p.currentBlock < kanshouDmg;
                attack(mi, AbstractGameAction.AttackEffect.SLASH_HORIZONTAL);
                if (causeDmg) {
                    addToBot(new ApplyPowerAction(p, this, new VulnerablePower(p, 1, true)));
                }
            }
        });
        // Phase transition: Rebirth → Unlimited Blade Works
        addMove(Intent.UNKNOWN, mi -> {
            CardCrawlGame.music.silenceTempBgmInstantly();
            CardCrawlGame.music.silenceBGMInstantly();
            addToBot(new SFXAction(Sounds.UBW_Incantation));
            addToBot(new HealAction(this, this, ModHelper.moreHPAscension(type) ? A9_HP_P2 : BASE_HP_P2));
            addToBot(new CanLoseAction());
            halfDead = false;
            addToBotAbstract(() -> {
                for (AbstractPower pw : powers) {
                    if (pw instanceof MindEyePower) {
                        powers.remove(pw);
                        break;
                    }
                }
                powers.add(new UnlimitedBladeWorksPower(this, 2));
            });
            AbstractDungeon.topLevelEffects.add(new FadeWipeParticle());
            addToBot(new VFXAction(new ChangeSceneEffect(ImageMaster.loadImage(vfxPath("UnlimitedBg")))));
            CardCrawlGame.music.unsilenceBGM();
            AbstractDungeon.scene.fadeOutAmbiance();
            AbstractDungeon.getCurrRoom().playBgmInstantly("UBW_Extended.mp3");
            addToBotAbstract(() -> { img = ImageMaster.loadImage(IMG2); });
        });
        // Phase 2: Projection - 1x12(16) hits
        addMoveA(Intent.ATTACK, projectionDmg, projectionHits, mi -> {
            shout(PROJECTION, Sounds.TraceOn);
            addToBot(new WaitAction(0.25F));
            attack(mi, AbstractGameAction.AttackEffect.SLASH_VERTICAL);
        });
        // Phase 1: Cladding: Svarga - 21(28) block + 2 Strength
        addMove(Intent.BUFF, mi -> {
            shout(CLADDING, Sounds.Segawaruku);
            addToBot(new WaitAction(0.25F));
            addToBot(new GainBlockAction(this, this, claddingBlock));
            addToBot(new ApplyPowerAction(this, this, new StrengthPower(this, 2)));
        });
        // Phase 2: Crane Wing Three-Connect - 5(6)x3 hits, then gain 2 Strength
        addMoveA(Intent.ATTACK, craneDmg, 3, mi -> {
            shout(CRANE_WING);
            attack(mi, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
            addToBot(new ApplyPowerAction(this, this, new StrengthPower(this, 2)));
        });
        // Phase 2: Caladbolg Burst - 20(24) damage, if player has Vulnerable reduce max HP
        addMoveA(Intent.ATTACK_DEBUFF, burstDmg, mi -> {
            shout(CALADBOLG_BURST, Sounds.Sokoda);
            attack(mi, AbstractGameAction.AttackEffect.BLUNT_HEAVY);
            if (p.hasPower(VulnerablePower.POWER_ID)) {
                addToBotAbstract(() -> p.decreaseMaxHealth(burstDmg));
            }
        });
    }

    @Override
    public void usePreBattleAction() {
        super.usePreBattleAction();
        AbstractDungeon.getCurrRoom().cannotLose = true;
        addToBot(new ApplyPowerAction(this, this, new MindEyePower(this, 2)));
    }

    @Override
    protected void getMove(int num) {
        if (form1) {
            // Phase 1
            if (firstTurn) {
                setMove(CALADBOLG);
                firstTurn = false;
                return;
            }
            if (secondTurn) {
                setMove(CLADDING);
                secondTurn = false;
                return;
            }
            if (thirdTurn) {
                setMove(KANSHOU);
                thirdTurn = false;
                return;
            }
            // 85% Kanshou, 15% Caladbolg (no consecutive Caladbolg)
            if (num < 85) {
                if (!lastMove(CALADBOLG)) {
                    setMove(KANSHOU);
                } else {
                    setMove(CLADDING);
                }
            } else {
                if (!lastMove(CALADBOLG)) {
                    setMove(CALADBOLG);
                } else {
                    setMove(KANSHOU);
                }
            }
        } else {
            // Phase 2
            if (firstTurn) {
                setMove(PROJECTION);
                firstTurn = false;
                ++moveCount;
                return;
            }
            // Fixed cycle: Projection → Crane Wing → Caladbolg Burst → repeat
            switch (moveCount % 3) {
                case 0:
                    setMove(PROJECTION);
                    break;
                case 1:
                    setMove(CRANE_WING);
                    break;
                case 2:
                    setMove(CALADBOLG_BURST);
                    break;
            }
        }
        ++moveCount;
    }

    @Override
    public void damage(DamageInfo info) {
        super.damage(info);

        if (currentHealth <= 0 && !halfDead && form1) {
            if (AbstractDungeon.getCurrRoom().cannotLose) {
                this.halfDead = true;
            }

            for (final AbstractPower pw : this.powers) {
                pw.onDeath();
            }
            for (final AbstractRelic r : AbstractDungeon.player.relics) {
                r.onMonsterDeath(this);
            }

            addToTop(new ClearCardQueueAction());

            setMove(REBIRTH);
            createIntent();
            addToBot(new SetMoveAction(this, REBIRTH, Intent.UNKNOWN));
            applyPowers();
            firstTurn = true;
            form1 = false;
        }
    }

    @Override
    public void die() {
        if (!AbstractDungeon.getCurrRoom().cannotLose) {
            super.die();
            this.useFastShakeAnimation(5.0f);
            CardCrawlGame.screenShake.rumble(4.0f);
            if (!CardHelper.hasCardWithID(Unlimited.ID) && AbstractDungeon.player instanceof Master) {
                AbstractDungeon.effectList.add(new ShowCardBrieflyEffect(new Unlimited()));
                NobleDeckCards.addCard(Unlimited.ID);
            }
            onBossVictoryLogic();
            onFinalBossVictoryLogic();
        }
    }

    /** SpirePatch: detect when the player plays an attack card and notify Emiya's powers. */
    @SpirePatch(clz = AbstractPlayer.class, method = "useCard")
    public static class OnPlayerUseCardPatch {
        @SpirePostfixPatch
        public static void Postfix(AbstractPlayer __instance, AbstractCard c, AbstractMonster monster, int energyOnUse) {
            if (c.type != AbstractCard.CardType.ATTACK) return;
            for (AbstractMonster m : AbstractDungeon.getMonsters().monsters) {
                if (m.isDead || m.isDying) continue;
                for (AbstractPower pw : m.powers) {
                    if (pw instanceof MindEyePower) {
                        ((MindEyePower) pw).onPlayerPlayAttackCard();
                    } else if (pw instanceof UnlimitedBladeWorksPower) {
                        ((UnlimitedBladeWorksPower) pw).onPlayerPlayAttackCard();
                    }
                }
            }
        }
    }
}
