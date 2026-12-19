package second_in_command.skills.exploration

import com.fs.starfarer.api.combat.MutableShipStatsAPI
import com.fs.starfarer.api.combat.ShipAPI
import com.fs.starfarer.api.combat.ShipVariantAPI
import com.fs.starfarer.api.impl.campaign.ids.Stats
import com.fs.starfarer.api.ui.TooltipMakerAPI
import com.fs.starfarer.api.util.Misc
import second_in_command.SCData
import second_in_command.specs.SCBaseSkillPlugin

class QuickManeuvers : SCBaseSkillPlugin() {

    private val EMERGENCY_BURN_CR_MULT = 0.2f    // 25% -> 5% CR cost
    private val EMERGENCY_BURN_BONUS_BURN = 2f   // +2 max burn on top of the ability's base +8
    private val EMERGENCY_BURN_COOLDOWN_MULT = 0.67f // -33% cooldown

    override fun getAffectsString(): String {
        return "fleet"
    }

    override fun addTooltip(data: SCData, tooltip: TooltipMakerAPI) {
        tooltip.addPara("+25%% maneuverability for the fleet outside of combat", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addPara("The \"Emergency Burn\" ability gains the following:", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addPara("   - Reduces fleet's combat readiness by 5%% instead", 0f, Misc.getTextColor(), Misc.getHighlightColor(), "5%")
        tooltip.addPara("   - +2 maximum burn level", 0f, Misc.getTextColor(), Misc.getHighlightColor(), "+2")
        tooltip.addPara("   - 100%% chance to evade asteroid impacts", 0f, Misc.getTextColor(), Misc.getHighlightColor(), "100%")
        tooltip.addPara("   - -33%% cooldown", 0f, Misc.getTextColor(), Misc.getHighlightColor(), "-33%")
    }

    override fun applyEffectsBeforeShipCreation(data: SCData, stats: MutableShipStatsAPI?, variant: ShipVariantAPI, hullSize: ShipAPI.HullSize?, id: String?) {

    }

    override fun applyEffectsAfterShipCreation(data: SCData, ship: ShipAPI?, variant: ShipVariantAPI, id: String?) {

    }

    override fun advance(data: SCData, amount: Float) {
        data.fleet.stats.accelerationMult.modifyPercent("sc_quick_maneuvers", 25f, "Quick Maneuvers")
        data.fleet.stats.dynamic.getStat(Stats.EMERGENCY_BURN_CR_MULT).modifyMult("sc_quick_maneuvers", EMERGENCY_BURN_CR_MULT)

        if (!data.isPlayer) return

        val ability = data.fleet.getAbility("emergency_burn") ?: return

        if (ability.isInProgress) {
            // Extra burn while active
            data.fleet.stats.fleetwideMaxBurnMod.modifyFlat("sc_quick_maneuvers_burn", EMERGENCY_BURN_BONUS_BURN, "Quick Maneuvers")

            // Full asteroid evasion while active (same mechanism vanilla-adjacent Sustained Burn abilities use -
            // setting this memory key on the fleet suppresses MagicAsteroidBeltTerrainPlugin's impact roll entirely)
            data.fleet.memoryWithoutUpdate.set("\$asteroidImpactTimeout", true, 0.3f)

            // Reset the one-shot cooldown-reduction flag so it can fire again next time this ability goes on cooldown
            data.fleet.memoryWithoutUpdate.unset("\$sc_qm_cd_applied")
        } else {
            data.fleet.stats.fleetwideMaxBurnMod.unmodify("sc_quick_maneuvers_burn")

            // Apply -33% cooldown exactly once, right as cooldown starts - NOT every tick, which would compound
            if (ability.isOnCooldown && !data.fleet.memoryWithoutUpdate.contains("\$sc_qm_cd_applied")) {
                ability.setCooldownLeft(ability.cooldownLeft * EMERGENCY_BURN_COOLDOWN_MULT)
                data.fleet.memoryWithoutUpdate.set("\$sc_qm_cd_applied", true, 999f)
            }
        }
    }

    override fun onActivation(data: SCData) {
        data.fleet.stats.accelerationMult.modifyPercent("sc_quick_maneuvers", 25f, "Quick Maneuvers")
        data.fleet.stats.dynamic.getStat(Stats.EMERGENCY_BURN_CR_MULT).modifyMult("sc_quick_maneuvers", EMERGENCY_BURN_CR_MULT)
    }

    override fun onDeactivation(data: SCData) {
        data.fleet.stats.dynamic.getStat(Stats.EMERGENCY_BURN_CR_MULT).unmodify("sc_quick_maneuvers")
        data.fleet.stats.accelerationMult.unmodify("sc_quick_maneuvers")
        if (data.isPlayer) {
            data.fleet.stats.fleetwideMaxBurnMod.unmodify("sc_quick_maneuvers_burn")
        }
    }

}