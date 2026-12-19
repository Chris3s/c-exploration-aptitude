package second_in_command.skills.exploration

import com.fs.starfarer.api.combat.MutableShipStatsAPI
import com.fs.starfarer.api.combat.ShipAPI
import com.fs.starfarer.api.combat.ShipVariantAPI
import com.fs.starfarer.api.impl.campaign.ids.Tags
import com.fs.starfarer.api.ui.TooltipMakerAPI
import com.fs.starfarer.api.util.Misc
import second_in_command.SCData
import second_in_command.specs.SCBaseSkillPlugin

class NeuralNetwork : SCBaseSkillPlugin() {

    override fun getAffectsString(): String {
        return "all automated ships in the fleet"
    }

    override fun addTooltip(data: SCData, tooltip: TooltipMakerAPI) {
        tooltip.addPara("+100%% CR recovery speed", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addPara("+100%% repair rate out of combat", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addPara("AI core automated point multipliers are reduced by 50%%.", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addSpacer(10f)
        tooltip.addPara(
            "New multipliers: " +
                    "%s for Alpha, " +
                    "%s for Beta, " +
                    "%s for Gamma.",
            0f, Misc.getGrayColor(), Misc.getHighlightColor(),
            "2.0x", "1.5x", "1.0x"
        )
    }

    override fun applyEffectsBeforeShipCreation(data: SCData, stats: MutableShipStatsAPI, variant: ShipVariantAPI, hullSize: ShipAPI.HullSize?, id: String) {
        // Clean up stats and return if the ship is not automated or lacks penalties
        if (!Misc.isAutomated(stats) || variant.hullSpec.hasTag(Tags.TAG_AUTOMATED_NO_PENALTY)) {
            stats.baseCRRecoveryRatePercentPerDay.unmodify("sc_neural_network_cr")
            stats.repairRatePercentPerDay.unmodify("sc_neural_network_cr") // Clean up repair rate
            stats.dynamic.getStat("sc_auto_points_mult").unmodify("sc_neural_network")
            return
        }

        // Adds +100% to both CR recovery speed and physical out-of-combat repair rate
        stats.baseCRRecoveryRatePercentPerDay.modifyPercent("sc_neural_network_cr", 100f)
        stats.repairRatePercentPerDay.modifyPercent("sc_neural_network_cr", 100f)

        val captain = stats.fleetMember?.captain
        if (captain != null && captain.isAICore) {
            stats.dynamic.getStat("sc_auto_points_mult").modifyMult("sc_neural_network", 0.5f)
        } else {
            stats.dynamic.getStat("sc_auto_points_mult").unmodify("sc_neural_network")
        }
    }

    override fun onDeactivation(data: SCData) {
        if (data.isNPC) return
        val fleet = data.fleet.fleetData.membersListCopy
        for (member in fleet) {
            // Clean up the dynamic automated ship points modifier
            member.stats.dynamic.getStat("sc_auto_points_mult").unmodify("sc_neural_network")

            member.stats.baseCRRecoveryRatePercentPerDay.unmodify("sc_neural_network_cr")
            member.stats.repairRatePercentPerDay.unmodify("sc_neural_network_cr")
        }
    }
}
