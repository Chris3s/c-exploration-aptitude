package second_in_command.skills.exploration

import com.fs.starfarer.api.campaign.CampaignFleetAPI
import com.fs.starfarer.api.ui.TooltipMakerAPI
import com.fs.starfarer.api.util.Misc
import org.magiclib.kotlin.isAutomated
import second_in_command.SCData
import second_in_command.specs.SCAptitudeSection
import second_in_command.specs.SCBaseAptitudePlugin

class AptitudeExploration : SCBaseAptitudePlugin() {

    companion object {

    }

    override fun addCodexDescription(tooltip: TooltipMakerAPI) {
        tooltip.addPara("This aptitude provides the capability of fielding Automated ships and supporting your fleet. " +
                "Automated ships have the unique benefit of being able to have AI Cores slotted in to them. " +
                "AI Cores when slotted in to ships act as strong officers, which further allow you to exceed the maximum capacity of 10 officers in your fleet.  ",
            0f, Misc.getTextColor(), Misc.getHighlightColor(), "Automated ships", "")

        tooltip.addSpacer(10f)

        tooltip.addPara("An effective automated fleet requires careful consideration of AI Core usage, and benefits from additional automated points and combat readiness increases from other aptitudes.", 0f)
    }

    override fun getOriginSkillId(): String {
        return "sc_exploration_support_drones"
    }

    override fun createSections() {

        var section1 = SCAptitudeSection(true, 0, "technology1")

        section1.addSkill("sc_exploration_neural_connection")
        section1.addSkill("sc_exploration_familiar_terrain")
        section1.addSkill("sc_exploration_quick_maneuvers")
        section1.addSkill("sc_exploration_survey_drones")
        addSection(section1)

        var section2 = SCAptitudeSection(true, 2, "technology3")
        section2.addSkill("sc_exploration_makeshift_modifications")
        section2.addSkill("sc_exploration_storm_surfer")
        section2.addSkill("sc_exploration_support_adjustments")
        addSection(section2)

        var section3 = SCAptitudeSection(false, 4, "technology5")
        section3.addSkill("sc_exploration_neural_network")
        section3.addSkill("sc_exploration_supply_drones")
        addSection(section3)

    }

    override fun getNPCFleetSpawnWeight(data: SCData, fleet: CampaignFleetAPI) : Float {
        if (fleet.flagship?.isAutomated() == true) return Float.MAX_VALUE

        if (fleet.fleetData.membersListCopy.any { it.isAutomated() }) return 3f

        return 0f
    }
}
