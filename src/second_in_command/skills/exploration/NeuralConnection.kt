package second_in_command.skills.exploration

import com.fs.starfarer.api.Global
import com.fs.starfarer.api.combat.MutableShipStatsAPI
import com.fs.starfarer.api.combat.ShipAPI
import com.fs.starfarer.api.combat.ShipVariantAPI
import com.fs.starfarer.api.ui.TooltipMakerAPI
import com.fs.starfarer.api.util.Misc
import second_in_command.SCData
import second_in_command.specs.SCBaseSkillPlugin

class NeuralConnection : SCBaseSkillPlugin() {

    override fun getAffectsString(): String {
        return "flagship"
    }

    override fun addTooltip(data: SCData, tooltip: TooltipMakerAPI) {
        tooltip.addPara("The player can be assigned to pilot automated ships", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addPara("   - The player counts as a 1x multiplier for automated points", 0f, Misc.getTextColor(), Misc.getHighlightColor(), "1x")
        tooltip.addPara("   - If this officer is unassigned, the player is moved to another ship", 0f, Misc.getTextColor(), Misc.getHighlightColor())
    }

    override fun applyEffectsBeforeShipCreation(data: SCData?, stats: MutableShipStatsAPI?, variant: ShipVariantAPI?, hullSize: ShipAPI.HullSize?, id: String?) {}

    override fun onDeactivation(data: SCData) {
        val fleet = Global.getSector().playerFleet ?: return
        val playership = fleet.fleetData.membersListCopy.find { it.captain?.isPlayer == true } ?: return

        if (Misc.isAutomated(playership)) {
            val members = fleet.fleetData.membersListCopy
            var nonAutomatedShip = members.find { !Misc.isAutomated(it) && (it.captain == null || it.captain.isDefault) }
            if (nonAutomatedShip == null) {
                nonAutomatedShip = members.find { !Misc.isAutomated(it) }
            }

            if (nonAutomatedShip != null) {
                nonAutomatedShip.captain = Global.getSector().playerPerson
                playership.captain = null
            }
        }
    }
}
