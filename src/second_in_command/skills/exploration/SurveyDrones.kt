package second_in_command.skills.exploration

import com.fs.starfarer.api.Global
import com.fs.starfarer.api.campaign.CargoAPI
import com.fs.starfarer.api.campaign.InteractionDialogAPI
import com.fs.starfarer.api.campaign.CampaignFleetAPI
import com.fs.starfarer.api.campaign.listeners.ShowLootListener
import com.fs.starfarer.api.combat.MutableShipStatsAPI
import com.fs.starfarer.api.combat.ShipAPI
import com.fs.starfarer.api.combat.ShipVariantAPI
import com.fs.starfarer.api.combat.WeaponAPI
import com.fs.starfarer.api.impl.campaign.ids.Entities
import com.fs.starfarer.api.impl.campaign.ids.Stats
import com.fs.starfarer.api.ui.TooltipMakerAPI
import com.fs.starfarer.api.util.Misc
import com.fs.starfarer.api.util.WeightedRandomPicker
import second_in_command.SCData
import second_in_command.specs.SCBaseSkillPlugin

class SurveyDrones : SCBaseSkillPlugin() {

    companion object {
        val weaponLootListener = SurveyDronesLootListener()
    }

    override fun getAffectsString(): String {
        return "fleet"
    }

    override fun addTooltip(data: SCData, tooltip: TooltipMakerAPI) {
        tooltip.addPara("-50%% resources required to survey planets", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addPara("Gains 3-6 rare weapons from major caches, major ruins, research stations, and derelict motherships", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
    }

    override fun applyEffectsBeforeShipCreation(data: SCData, stats: MutableShipStatsAPI?, variant: ShipVariantAPI, hullSize: ShipAPI.HullSize?, id: String?) {}
    override fun applyEffectsAfterShipCreation(data: SCData, ship: ShipAPI?, variant: ShipVariantAPI, id: String?) {}
    override fun advance(data: SCData, amount: Float) {}

    override fun onActivation(data: SCData) {
        super.onActivation(data)
        if (data.isPlayer) {
            data.fleet.stats.dynamic.getStat(Stats.SURVEY_COST_MULT).modifyMult("sc_survey_drones", 0.5f, "Survey Drones")

            if (!Global.getSector().listenerManager.hasListener(weaponLootListener)) {
                Global.getSector().listenerManager.addListener(weaponLootListener)
            }
        }
    }

    override fun onDeactivation(data: SCData) {
        super.onDeactivation(data)
        if (data.isPlayer) {
            data.fleet.stats.dynamic.getStat(Stats.SURVEY_COST_MULT).unmodify("sc_survey_drones")
            Global.getSector().listenerManager.removeListener(weaponLootListener)
        }
    }

    class SurveyDronesLootListener : ShowLootListener {

        // Tier-weighting shape (matching C-Expanded Surveying's weapon
        // reward): t3 most common, t2/t4 equal below that, t5+ rarest,
        // tier < 2 excluded entirely.
        private fun tierWeight(tier: Int): Float = when {
            tier == 3 -> 4f
            tier == 2 || tier == 4 -> 2f
            tier >= 5 -> 1f
            else -> 0f
        }

        override fun reportAboutToShowLootToPlayer(loot: CargoAPI?, dialog: InteractionDialogAPI?) {
            if (loot == null || dialog == null) return
            val entity = dialog.interactionTarget ?: return

            if (entity is CampaignFleetAPI) return

            val entityId = entity.customEntitySpec?.id ?: ""
            val entityName = entity.name?.lowercase() ?: ""
            val internalId = entity.id?.lowercase() ?: ""

            var isMajorTarget = false

            // 1. Check for specific station and cache IDs (Inclusions) using names and internal specs
            if (entityId == Entities.STATION_RESEARCH ||
                entityId == Entities.DERELICT_MOTHERSHIP ||
                entityName.contains("research") ||
                entityName.contains("weapons_cache") ||
                entityName.contains("technology_cache") ||
                internalId.contains("research") ||
                internalId.contains("weapons_cache") ||
                internalId.contains("technology_cache")) {
                isMajorTarget = true
            }

            // 2. Check for major ruins conditions on the planet market
            if (!isMajorTarget && entity.getTags().contains("ruins") && entity.market != null) {
                val market = entity.market
                if (market.hasCondition("ruins_widespread") ||
                    market.hasCondition("ruins_extensive") ||
                    market.hasCondition("ruins_vast")) {
                    isMajorTarget = true
                }
            }

            // Exit if the entity doesn't match any of our major targets
            if (!isMajorTarget) return

            // Build guaranteed (tier 3+) and bonus (tier 2+) pools, same
            // exclusions and weighting as C-Expanded Surveying's weapon
            // reward: system weapons, system_hullmod/restricted/no_drop/
            // no_sell tags, and this mod's own "minilaser" prefix exclusion.
            val guaranteedPicker = WeightedRandomPicker<String>()
            val bonusPicker = WeightedRandomPicker<String>()
            for (spec in Global.getSettings().allWeaponSpecs) {
                if (spec.weaponId == null) continue
                if (spec.weaponId.startsWith("minilaser")) continue
                if (spec.type == WeaponAPI.WeaponType.SYSTEM) continue
                if (spec.hasTag("system_hullmod")) continue
                if (spec.hasTag("restricted") || spec.hasTag("no_drop") || spec.hasTag("no_sell")) continue

                val w = tierWeight(spec.tier) * spec.rarity
                if (w <= 0f) continue

                if (spec.tier >= 3) guaranteedPicker.add(spec.weaponId, w)
                bonusPicker.add(spec.weaponId, w) // tier 2+ pool
            }
            if (guaranteedPicker.isEmpty) return

            val guaranteedId = guaranteedPicker.pick()
            if (guaranteedId != null) loot.addWeapons(guaranteedId, 1)

            // 2-5 bonus items, peak in the middle (3-4).
            val bonusCount = WeightedRandomPicker<Int>().apply {
                add(2, 2f)
                add(3, 3f)
                add(4, 2f)
                add(5, 1f)
            }.pick() ?: 2

            if (!bonusPicker.isEmpty) {
                for (i in 0 until bonusCount) {
                    val weaponId = bonusPicker.pick() ?: continue
                    loot.addWeapons(weaponId, 1)
                }
            }
        }
    }
}