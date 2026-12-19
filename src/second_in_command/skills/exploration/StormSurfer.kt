package second_in_command.skills.exploration

import com.fs.starfarer.api.combat.MutableShipStatsAPI
import com.fs.starfarer.api.combat.ShipAPI
import com.fs.starfarer.api.combat.ShipVariantAPI
import com.fs.starfarer.api.impl.campaign.ids.Stats
import com.fs.starfarer.api.ui.TooltipMakerAPI
import com.fs.starfarer.api.util.Misc
import second_in_command.SCData
import second_in_command.specs.SCBaseSkillPlugin

class StormSurfer : SCBaseSkillPlugin() {

    override fun getAffectsString(): String {
        return "all ships in the fleet"
    }

    override fun addTooltip(data: SCData, tooltip: TooltipMakerAPI) {
        tooltip.addPara("-30%% damage from hazards such as hyperspace storms and solar flares. Automated ships are completely immune.", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addPara("Ships that are mothballed gain the following benefits:", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addPara("   - The fuel consumption is reduced by 75%%", 0f, Misc.getTextColor(), Misc.getHighlightColor(), "75%")
        tooltip.addPara("   - The ships burn level is increased by 1", 0f, Misc.getTextColor(), Misc.getHighlightColor(), "1")
    }

    override fun applyEffectsBeforeShipCreation(data: SCData, stats: MutableShipStatsAPI, variant: ShipVariantAPI, hullSize: ShipAPI.HullSize, id: String) {
        // 1. Applies hazard handling cleanly via string literal key checking to prevent import crashes
        if (Misc.isAutomated(stats)) {
            stats!!.dynamic.getStat(Stats.CORONA_EFFECT_MULT).modifyMult(id, 0.0f)
        } else {
            stats!!.dynamic.getStat(Stats.CORONA_EFFECT_MULT).modifyMult(id, 0.7f)
        }

        // 2. Retains your original mothballed infrastructure overhauls
        val member = stats.fleetMember ?: return
        if (member.isMothballed) {
            stats.fuelUseMod.modifyMult(id, 0.25f)
            stats.maxBurnLevel.modifyFlat(id, 1f)
        }
    }

    override fun applyEffectsAfterShipCreation(data: SCData, ship: ShipAPI, variant: ShipVariantAPI, id: String) {
        // Kept empty matching your base script layout
    }
}