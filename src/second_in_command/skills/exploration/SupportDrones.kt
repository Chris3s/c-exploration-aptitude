package second_in_command.skills.exploration

import com.fs.starfarer.api.impl.campaign.AICoreOfficerPluginImpl
import com.fs.starfarer.api.impl.campaign.ids.Stats
import com.fs.starfarer.api.impl.campaign.ids.Strings
import com.fs.starfarer.api.ui.TooltipMakerAPI
import com.fs.starfarer.api.util.Misc
import second_in_command.SCData
import second_in_command.SCUtils
import second_in_command.misc.SCSettings
import second_in_command.scripts.AutomatedShipsManager
import second_in_command.skills.automated.SCBaseAutoPointsSkillPlugin
import kotlin.math.roundToInt

class SupportDrones : SCBaseAutoPointsSkillPlugin() {

    override fun getProvidedPoints(): Int {
        return (60 * SCSettings.autoPointsMult).toInt()
    }

    // OVERRIDE: This changes the framework's automatic header text to "Affects: fleet"
    override fun getAffectsString(): String {
        return "fleet"
    }

    override fun addTooltip(data: SCData, tooltip: TooltipMakerAPI) {
        tooltip.addPara("+2 to burn level at which the fleet is considered to be moving slowly*", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addPara("-20%% terrain movement penalty from all applicable terrain", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addSpacer(10f)
        tooltip.addPara("*A slow moving fleet is harder to detect in some types of terrain, and can avoid some hazards. Some abilities also make the fleet " +
                "move slowly when activated. A fleet is considered slow-moving at a burn level of half of its slowest ship.", 0f, Misc.getGrayColor(), Misc.getHighlightColor())

        tooltip.addSpacer(10f)
        if (data.isNPC) {
            tooltip.addPara("Enables the fleet to field automated ships", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
            tooltip.addPara("Automated ships can only be captained by AI cores", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
            return
        }

        var manager = AutomatedShipsManager.get()
        var provided = getProvidedPoints()
        var maximum = manager.getMaximumDP()
        var used = manager.getUsedDP()
        tooltip.addPara("+$provided automated ship points", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addPara("Deployment points bonus from objectives is at least 10%% of the battle size, even if holding no objectives", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())

        tooltip.addSpacer(10f)

        tooltip.addPara("Having more than zero automated ship points enables the recovery of automated ships", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())
        tooltip.addPara("Automated ships can only be captained by AI cores", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())

        tooltip.addSpacer(10f)

        if (!data.isSkillActive(spec.id)) {
            maximum += provided
        }

        var bonus = SCUtils.computeThresholdBonus(used, manager.MAX_CR_BONUS, maximum)

        tooltip.addPara("+${bonus.toInt()}%% combat readiness (maximum ${manager.MAX_CR_BONUS.toInt()}%%) - shared across similar skills - offsets built-in 100%% penalty", 0f, Misc.getHighlightColor(), Misc.getHighlightColor())

        tooltip.addPara("   - At maximum effectiveness while less than your total budget of automated ship points is used", 0f,
            Misc.getTextColor(), Misc.getHighlightColor() )

        tooltip.addPara("   - Your maximum budget, including the amount provided by this skill, is at ${maximum.toInt()} automated ship points", 0f,
            Misc.getTextColor(), Misc.getHighlightColor(), "${maximum.toInt()}")

        tooltip.addPara("   - Your fleet currently uses ${used.toInt()} automated ship points", 0f,
            Misc.getTextColor(), Misc.getHighlightColor(), "${used.toInt()}")

        tooltip.addSpacer(10f)

        val alpha = AICoreOfficerPluginImpl.ALPHA_MULT.roundToInt()
        val beta = AICoreOfficerPluginImpl.BETA_MULT.roundToInt()
        val gamma = AICoreOfficerPluginImpl.GAMMA_MULT.roundToInt()
        var label = tooltip.addPara("" +
                "The total \"automated ship points\" are equal to the deployment points cost of " +
                "all automated ships in the fleet, with a multiplier for installed AI cores - " +
                "${alpha}${Strings.X} for an Alpha Core, " +
                "${beta}${Strings.X} for an Beta Core, " +
                "${gamma}${Strings.X} for a Gamma Core. " +
                "Due to safety interlocks, ships with AI cores do not contribute to the deployment point distribution.", 0f,
            Misc.getGrayColor(), Misc.getHighlightColor())

        label.setHighlight("${alpha}${Strings.X}", "${beta}${Strings.X}", "${gamma}${Strings.X}", "do not contribute to the deployment point distribution")
        label.setHighlightColors(Misc.getHighlightColor(), Misc.getHighlightColor(), Misc.getHighlightColor(), Misc.getNegativeHighlightColor())

    }

    override fun advance(data: SCData, amunt: Float?) {
        super.advance(data, amunt)

        if (data.isPlayer) {
            data.commander.stats.getDynamic().getMod(Stats.DEPLOYMENT_POINTS_MIN_FRACTION_OF_BATTLE_SIZE_BONUS_MOD)
                .modifyFlat(id, 0.1f)
        }

        data.commander.stats.dynamic.getStat(Stats.NAVIGATION_PENALTY_MULT)
            .modifyFlat("sc_support_drones", -0.2f)

        data.fleet.stats.dynamic.getMod(Stats.MOVE_SLOW_SPEED_BONUS_MOD)
            .modifyFlat("sc_support_drones", 2f, "Support Drones")
    }

    override fun onActivation(data: SCData) {
        data.commander.stats.dynamic.getStat(Stats.NAVIGATION_PENALTY_MULT).modifyFlat("sc_support_drones", -0.2f)
        data.fleet.stats.dynamic.getMod(Stats.MOVE_SLOW_SPEED_BONUS_MOD).modifyFlat("sc_support_drones", 2f, "Support Drones")
    }

    override fun onDeactivation(data: SCData) {
        super.onDeactivation(data)

        // Clean up player-specific modifications
        if (data.isPlayer) {
            data.commander.stats.getDynamic().getMod(Stats.DEPLOYMENT_POINTS_MIN_FRACTION_OF_BATTLE_SIZE_BONUS_MOD)
                .unmodify(id)
        }

        // Clean up fleet and navigation modifications
        data.commander.stats.dynamic.getStat(Stats.NAVIGATION_PENALTY_MULT)
            .unmodify("sc_support_drones")

        data.fleet.stats.dynamic.getMod(Stats.MOVE_SLOW_SPEED_BONUS_MOD)
            .unmodify("sc_support_drones")
    }
}
