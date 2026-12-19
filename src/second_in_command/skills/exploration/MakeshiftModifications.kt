package second_in_command.skills.exploration

import com.fs.starfarer.api.Global
import com.fs.starfarer.api.combat.MutableShipStatsAPI
import com.fs.starfarer.api.combat.ShipAPI
import com.fs.starfarer.api.combat.ShipVariantAPI
import com.fs.starfarer.api.impl.campaign.ids.Stats
import com.fs.starfarer.api.impl.campaign.ids.Tags
import com.fs.starfarer.api.ui.TooltipMakerAPI
import com.fs.starfarer.api.util.Misc
import second_in_command.SCData
import second_in_command.scripts.AutomatedShipsManager
import second_in_command.skills.automated.SCBaseAutoPointsSkillPlugin

class MakeshiftModifications : SCBaseAutoPointsSkillPlugin() {

    companion object {
        var dmodSpecs = Global.getSettings().allHullModSpecs.filter { it.hasTag(Tags.HULLMOD_DMOD) }.map { it.id }

        fun reapplyDmods(variant: ShipVariantAPI, hullSize: ShipAPI.HullSize?, stats: MutableShipStatsAPI) {
            if (variant.hasTag("sc_applied_dmods_this_frame")) return
            variant.addTag("sc_applied_dmods_this_frame")

            var hmods = variant.permaMods
            for (hmod in hmods) {
                if (dmodSpecs.contains(hmod)) {
                    var spec = Global.getSettings().getHullModSpec(hmod) ?: continue
                    var plugin = spec.effect
                    plugin.applyEffectsBeforeShipCreation(hullSize, stats, hmod)
                }
            }
            variant.removeTag("sc_applied_dmods_this_frame")
        }
    }

    // Provides the 45 automated ship points via the Second in Command base plugin
    override fun getProvidedPoints(): Int {
        return 45
    }

    // OVERRIDE: Sets the framework's automatic header text to "Affects: fleet" at the very top
    override fun getAffectsString(): String {
        return "fleet"
    }

    override fun addTooltip(data: SCData, tooltip: TooltipMakerAPI) {
        // --- SECTION 1: Fleet-wide Automated Points & Rugged Construction ---
        val manager = AutomatedShipsManager.get()
        var provided = getProvidedPoints()
        var maximum = manager.getMaximumDP()
        val used = manager.getUsedDP()

        tooltip.addPara("+$provided automated ship points", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addPara("Ships with the \"Rugged Construction\" hullmod use 25%% less automated ship points.", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())

        tooltip.addSpacer(10f)

        if (!data.isSkillActive(spec.id)) {
            maximum += provided
        }

        tooltip.addPara("   - Maximum budget (including this skill): ${maximum.toInt()} points. Fleet currently using: ${used.toInt()} points.", 0f, Misc.getGrayColor(), Misc.getHighlightColor(), "${maximum.toInt()}", "${used.toInt()}")

        tooltip.addSpacer(15f)

        // --- SECTION 2: Ship-Specific D-Mod Mitigation ---
        // Manually drawing the separate target scope section header below the automated points block
        tooltip.addPara("Affects: all ships in the fleet", 0f, Misc.getGrayColor(), Misc.getBasePlayerColor(), "all ships in the fleet")
        tooltip.addSpacer(5f)

        tooltip.addPara("Reduces most negative effects of d-mods by 20%%*. This effect is doubled to 40%% for automated ships.", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addSpacer(5f)
        tooltip.addPara("*This effect stacks multiplicatively with others of the same kind", 0f, Misc.getGrayColor(), Misc.getHighlightColor(), "multiplicatively")
    }

    override fun applyEffectsBeforeShipCreation(data: SCData, stats: MutableShipStatsAPI, variant: ShipVariantAPI, hullSize: ShipAPI.HullSize?, id: String?) {
        // Checking for the direct system string ID "rugged" handles the check safely.
        if (variant.hasHullMod("rugged")) {
            stats.dynamic.getStat("sc_auto_points_mult").modifyMult(id, 0.75f) // 25% discount
        } else {
            stats.dynamic.getStat("sc_auto_points_mult").unmodify(id)
        }

        // D-Mod mitigation scaling logic
        if (Misc.isAutomated(stats)) {
            stats.dynamic.getStat(Stats.DMOD_EFFECT_MULT).modifyMult(id, 0.60f) // 40% reduction (doubled)
        } else {
            stats.dynamic.getStat(Stats.DMOD_EFFECT_MULT).modifyMult(id, 0.80f) // 20% reduction
        }

        reapplyDmods(variant, hullSize, stats)
    }

    override fun applyEffectsAfterShipCreation(data: SCData, ship: ShipAPI?, variant: ShipVariantAPI, id: String?) {
    }

    override fun onDeactivation(data: SCData) {
        super.onDeactivation(data)
        if (data.isNPC || data.fleet == null) return

        val id = spec.id
        val fleet = data.fleet.fleetData.membersListCopy
        for (member in fleet) {
            val memberStats = member.stats ?: continue
            memberStats.dynamic.getStat("sc_auto_points_mult").unmodify(id)
            memberStats.dynamic.getStat(Stats.DMOD_EFFECT_MULT).unmodify(id)
        }
    }
}
