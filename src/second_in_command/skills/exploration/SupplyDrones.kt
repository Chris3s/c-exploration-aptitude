package second_in_command.skills.exploration

import com.fs.starfarer.api.combat.MutableShipStatsAPI
import com.fs.starfarer.api.combat.ShipAPI
import com.fs.starfarer.api.combat.ShipVariantAPI
import com.fs.starfarer.api.ui.TooltipMakerAPI
import com.fs.starfarer.api.util.Misc
import second_in_command.SCData
import second_in_command.specs.SCBaseSkillPlugin

class SupplyDrones : SCBaseSkillPlugin() {

    override fun getAffectsString(): String {
        return "all ships in the fleet"
    }

    override fun addTooltip(data: SCData, tooltip: TooltipMakerAPI) {
        tooltip.addPara("At 120 total fleet deployment points (DP) or below:", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addSpacer(5f)
        tooltip.addPara("   - +100%% CR recovery speed", 0f, Misc.getTextColor(), Misc.getHighlightColor(), "+100%")
        tooltip.addPara("   - +100%% repair rate outside of combat", 0f, Misc.getTextColor(), Misc.getHighlightColor(), "+100%")
        tooltip.addSpacer(10f)
        tooltip.addPara("*Scales down linearly to +50%% as total fleet DP increases from 120 to 240.", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())

        val currentDP = data.fleet.getFleetPoints()
        val activePercent = (calculateBonus(currentDP.toFloat()) * 100f).toInt()

        tooltip.addSpacer(10f)
        tooltip.addPara(
            "Current fleet DP: $currentDP -> Active Bonus: +$activePercent%% CR recovery and repair rate outside of combat.",
            0f, Misc.getGrayColor(), Misc.getHighlightColor(), "$currentDP", "+$activePercent%"
        )
    }

    override fun applyEffectsBeforeShipCreation(data: SCData, stats: MutableShipStatsAPI, variant: ShipVariantAPI, hullSize: ShipAPI.HullSize?, id: String) {
        if (!data.isPlayer) {
            stats.baseCRRecoveryRatePercentPerDay.unmodify("sc_supply_drones")
            stats.repairRatePercentPerDay.unmodify("sc_supply_drones") // Clean up non-player logic
            return
        }

        val fleetDP = data.fleet.getFleetPoints().toFloat()
        val dynamicBonus = calculateBonus(fleetDP) // Returns 1.0f (max) or 0.5f (min)

        // Applies both buffs at the exact same dynamically calculated scale
        stats.baseCRRecoveryRatePercentPerDay.modifyPercent("sc_supply_drones", dynamicBonus * 100f)
        stats.repairRatePercentPerDay.modifyPercent("sc_supply_drones", dynamicBonus * 100f)
    }

    override fun onDeactivation(data: SCData) {
        super.onDeactivation(data)
        val members = data.fleet.fleetData.membersListCopy
        for (member in members) {
            member.stats.baseCRRecoveryRatePercentPerDay.unmodify("sc_supply_drones")
            member.stats.repairRatePercentPerDay.unmodify("sc_supply_drones")
        }
    }

    private fun calculateBonus(fleetDP: Float): Float {
        val minDP = 120f
        val maxDP = 240f
        val maxBonus = 1.0f  // +100%
        val minBonus = 0.5f  // +50%

        return when {
            fleetDP <= minDP -> maxBonus
            fleetDP >= maxDP -> minBonus
            else -> {
                val fraction = (fleetDP - minDP) / (maxDP - minDP)
                maxBonus - (fraction * (maxBonus - minBonus))
            }
        }
    }
}
