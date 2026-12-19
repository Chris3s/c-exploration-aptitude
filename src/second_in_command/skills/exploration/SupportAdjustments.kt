package second_in_command.skills.exploration

import com.fs.starfarer.api.Global
import com.fs.starfarer.api.combat.MutableShipStatsAPI
import com.fs.starfarer.api.combat.ShipAPI
import com.fs.starfarer.api.combat.ShipVariantAPI
import com.fs.starfarer.api.impl.campaign.ids.Stats
import com.fs.starfarer.api.ui.TooltipMakerAPI
import com.fs.starfarer.api.util.Misc
import second_in_command.SCData
import second_in_command.specs.SCBaseSkillPlugin

class SupportAdjustments : SCBaseSkillPlugin() {

    private val flatBonusRegular = 10f
    private val flatBonusSmod = 5f

    private val maneuverBonusRegular = 10f
    private val maneuverBonusSmod = 5f

    private val hullDamageReductionRegular = 5f
    private val hullDamageReductionSmod = 2.5f

    override fun getAffectsString(): String {
        return "all ships in the fleet with logistics hullmods"
    }

    override fun addTooltip(data: SCData, tooltip: TooltipMakerAPI) {
        tooltip.addPara("For each logistics hullmod installed on a ship:", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addSpacer(5f)
        tooltip.addPara(
            "   - +${flatBonusRegular.toInt()}%% Vent rate, Ship Mass*, Maneuverability, and -${hullDamageReductionRegular.toInt()}%% Hull Damage Taken.",
            0f, Misc.getTextColor(), Misc.getHighlightColor(),
            "+${flatBonusRegular.toInt()}%", "-${hullDamageReductionRegular.toInt()}%"
        )
        tooltip.addSpacer(5f)
        tooltip.addPara("For each S-Mod logistics hullmod built-in on a ship:", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addSpacer(5f)
        // Extracted string formatting here to solve the Kotlin nested quote syntax error
        val smodDamageStr = String.format("%.1f", hullDamageReductionSmod)
        tooltip.addPara(
            "   - +${flatBonusSmod.toInt()}%% Vent rate, Ship Mass*, Maneuverability, and -$smodDamageStr%% Hull Damage Taken.",
            0f, Misc.getTextColor(), Misc.getHighlightColor(),
            "+${flatBonusSmod.toInt()}%", "-$smodDamageStr%"
        )

        tooltip.addSpacer(10f)
        tooltip.addPara("* Ship mass is primarily used for collision damage calculations.", 0f, Misc.getGrayColor(), Misc.getHighlightColor())
    }

    override fun advance(data: SCData, amount: Float) {
    }

    override fun applyEffectsBeforeShipCreation(data: SCData, stats: MutableShipStatsAPI?, variant: ShipVariantAPI, hullSize: ShipAPI.HullSize?, id: String?) {
        stats!!.dynamic?.getMod(Stats.ACT_AS_COMBAT_SHIP)?.modifyFlat(id, 1f)
        applyLogisticsModifiers(stats, variant, id!!)
    }

    override fun applyEffectsAfterShipCreation(data: SCData, ship: ShipAPI, variant: ShipVariantAPI, id: String?) {
        val stats = ship.mutableStats ?: return
        applyLogisticsModifiers(stats, variant, id!!)

        val markerKey = "sc_support_adjustments_mass_applied"
        if (ship.customData.containsKey(markerKey)) return

        val member = stats.fleetMember
        val trueVariant = member?.variant ?: variant
        val allHullmods = trueVariant.hullMods ?: emptyList<String>()
        val smodsList = trueVariant.sMods ?: emptyList<String>()
        val baseBuiltInMods = member?.hullSpec?.builtInMods ?: emptyList<String>()

        var regularLogisticsCount = 0
        var smodLogisticsCount = 0

        for (modId in allHullmods) {
            val spec = Global.getSettings().getHullModSpec(modId) ?: continue
            if (!spec.hasTag("logistics")) continue

            // If it's an S-Mod logistics hullmod, track it separately
            if (smodsList.contains(modId)) {
                smodLogisticsCount++
                continue
            }

            // Skip standard hull spec built-ins that aren't S-mods
            if (baseBuiltInMods.contains(modId)) continue

            regularLogisticsCount++
        }

        // Apply mass calculations scaling across both categories separately
        if (regularLogisticsCount > 0 || smodLogisticsCount > 0) {
            val baseMass = ship.mass
            val regularMassBonus = baseMass * (0.10f * regularLogisticsCount)
            val smodMassBonus = baseMass * (0.05f * smodLogisticsCount)

            ship.mass += (regularMassBonus + smodMassBonus)
        }

        ship.setCustomData(markerKey, true)
    }

    private fun applyLogisticsModifiers(stats: MutableShipStatsAPI, variant: ShipVariantAPI, id: String) {
        val member = stats.fleetMember
        val trueVariant = member?.variant ?: variant

        val allHullmods = trueVariant.hullMods ?: return
        val smodsList = trueVariant.sMods ?: emptyList<String>()
        val baseBuiltInMods = member?.hullSpec?.builtInMods ?: emptyList<String>()

        var cumulativeBonusPercent = 0f
        var cumulativeManeuverPercent = 0f
        var cumulativeDamageReductionPercent = 0f

        for (modId in allHullmods) {
            val spec = Global.getSettings().getHullModSpec(modId) ?: continue
            if (!spec.hasTag("logistics")) continue

            if (smodsList.contains(modId)) {
                cumulativeBonusPercent += flatBonusSmod
                cumulativeManeuverPercent += maneuverBonusSmod
                cumulativeDamageReductionPercent += hullDamageReductionSmod
                continue
            }

            if (baseBuiltInMods.contains(modId)) {
                continue
            }

            cumulativeBonusPercent += flatBonusRegular
            cumulativeManeuverPercent += maneuverBonusRegular
            cumulativeDamageReductionPercent += hullDamageReductionRegular
        }

        if (cumulativeBonusPercent > 0f) {
            stats.ventRateMult.modifyPercent(id, cumulativeBonusPercent)
        } else {
            stats.ventRateMult.unmodify(id)
        }
        stats.fluxCapacity.unmodify(id)

        val maneuverStats = listOf(stats.acceleration, stats.deceleration, stats.turnAcceleration, stats.maxTurnRate)
        if (cumulativeManeuverPercent > 0f) {
            maneuverStats.forEach { it.modifyPercent(id, cumulativeManeuverPercent) }
        } else {
            maneuverStats.forEach { it.unmodify(id) }
        }

        if (cumulativeDamageReductionPercent > 0f) {
            stats.hullDamageTakenMult.modifyPercent(id, -cumulativeDamageReductionPercent)
        } else {
            stats.hullDamageTakenMult.unmodify(id)
        }
    }

    override fun onDeactivation(data: SCData) {
        super.onDeactivation(data)
        if (data.isNPC || data.fleet == null) return

        val id = "sc_support_adjustments"
        for (member in data.fleet.fleetData.membersListCopy) {
            val s = member.stats ?: continue
            s.dynamic?.getMod(Stats.ACT_AS_COMBAT_SHIP)?.unmodify(id)
            s.ventRateMult.unmodify(id)
            s.fluxCapacity.unmodify(id)

            val maneuverStats = listOf(s.acceleration, s.deceleration, s.turnAcceleration, s.maxTurnRate)
            maneuverStats.forEach { it.unmodify(id) }

            s.hullDamageTakenMult.unmodify(id)
        }
    }
}
