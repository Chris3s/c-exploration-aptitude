package second_in_command

import com.fs.starfarer.api.BaseModPlugin
import com.fs.starfarer.api.Global
import second_in_command.scripts.SCNeuralConnectionScript

class SCExplorationModPlugin : BaseModPlugin() {

    override fun onGameLoad(newGame: Boolean) {
        Global.getSector().registerPlugin(SCExplorationCampaignPlugin())
        Global.getSector().addTransientScript(SCNeuralConnectionScript())
    }

}
