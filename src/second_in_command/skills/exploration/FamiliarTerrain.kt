package second_in_command.skills.exploration

import com.fs.starfarer.api.impl.campaign.ids.Stats
import com.fs.starfarer.api.ui.TooltipMakerAPI
import com.fs.starfarer.api.util.Misc
import second_in_command.SCData
import second_in_command.specs.SCBaseSkillPlugin

class FamiliarTerrain : SCBaseSkillPlugin() {

    override fun getAffectsString(): String {
        return "fleet"
    }

    override fun addTooltip(data: SCData, tooltip: TooltipMakerAPI) {

        tooltip.addPara("+2 to burn level at which the fleet is considered to be moving slowly*", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addPara("-30%% terrain movement penalty from all applicable terrain", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addSpacer(5f)
        tooltip.addPara("*A slow moving fleet is harder to detect in some types of terrain, and can avoid some hazards. Some abilities also make the fleet " +
                "move slowly when activated. A fleet is considered slow-moving at a burn level of half of its slowest ship.", 0f, Misc.getGrayColor(), Misc.getHighlightColor())
    }

    override fun advance(data: SCData, amount: Float) {
        data.commander.stats.dynamic.getStat(Stats.NAVIGATION_PENALTY_MULT).modifyFlat("sc_familiar_terrain", -0.3f)
        data.fleet.stats.dynamic.getMod(Stats.MOVE_SLOW_SPEED_BONUS_MOD).modifyFlat("sc_familiar_terrain", 2f, "Familiar Terrain")
    }

    override fun onActivation(data: SCData) {
        data.commander.stats.dynamic.getStat(Stats.NAVIGATION_PENALTY_MULT).modifyFlat("sc_familiar_terrain", -0.3f)
        data.fleet.stats.dynamic.getMod(Stats.MOVE_SLOW_SPEED_BONUS_MOD).modifyFlat("sc_familiar_terrain", 2f, "Familiar Terrain")
    }

    override fun onDeactivation(data: SCData) {
        data.commander.stats.dynamic.getStat(Stats.NAVIGATION_PENALTY_MULT).unmodify("sc_familiar_terrain")
        data.fleet.stats.dynamic.getMod(Stats.MOVE_SLOW_SPEED_BONUS_MOD).unmodify("sc_familiar_terrain")
    }

}