import common.Automation;
import common.Lookup;
import java.util.List;
import star.automation.AutomationBlock;
import star.automation.MeshAutomationBlock;
import star.automation.SimDriverWorkflow;
import star.automation.SimDriverWorkflowManager;
import star.base.neo.NamedObject;
import star.common.FilenamePostfixMode;
import star.common.SaveSimulationAutomationBlock;
import star.common.Simulation;
import star.common.SolvePhysics;
import star.vis.ExportAutomationBlock;
import star.vis.PlotExportHardcopyFileFormat;
import star.vis.PlotExportType;
import star.vis.SceneExportHardcopyFileFormat;
import star.vis.SceneExportType;

// Channel run sequence: mesh, solve until the stopping criterion, save, then export the scene and the plot.
public class ChannelFlowAutomation extends Automation {

    private static final String SEQUENCE = "channel-flow-run";
    private static final String MESH = "Mesh";
    private static final String RUN = "Run";
    private static final String SAVE = "Save";
    private static final String EXPORT = "Export";

    public ChannelFlowAutomation() {
        sequence(SEQUENCE);
        block(MeshAutomationBlock.class, MESH);
        block(SolvePhysics.class, RUN);
        block(SaveSimulationAutomationBlock.class, SAVE);
        block(ExportAutomationBlock.class, EXPORT);
    }

    // Pass 2: set what the run block solves, what the save block writes and what the export block writes.
    @Override
    public void configure(Simulation sim) {
        // The run block solves the channel continuum.
        SolvePhysics run = (SolvePhysics) find(sim, RUN);
        run.getSimulationObjects().setObjects(List.of(
            Lookup.byName(sim.getContinuumManager().getObjects(), "continuum", ChannelFlowContinua.NAME)));

        // The save block writes the solved simulation next to the built one. The built one stays as it is.
        SaveSimulationAutomationBlock save = (SaveSimulationAutomationBlock) find(sim, SAVE);
        save.setBaseFilename("simulation_solved");

        // The export block writes the scene and the plot as PNG files, next to the solved simulation.
        // The names are the base name plus the object name, with nothing after them.
        ExportAutomationBlock export = (ExportAutomationBlock) find(sim, EXPORT);
        export.getSources().setObjects(List.<NamedObject>of(
            Lookup.byName(sim.getSceneManager().getObjects(), "scene", ChannelFlowScenes.MID_SPAN_SCENE),
            Lookup.byName(sim.getPlotManager().getObjects(), "plot", ChannelFlowPlots.VELOCITY_PROFILE)));
        export.setBaseFilename("channel_flow_");
        export.setPostfixMode(FilenamePostfixMode.NONE);
        export.getSceneSettings().setExportType(SceneExportType.HARDCOPY);
        export.getSceneSettings().getHardcopySettings().setFileFormat(SceneExportHardcopyFileFormat.PNG);
        export.getPlotSettings().setExportType(PlotExportType.HARDCOPY);
        export.getPlotSettings().getHardcopySettings().setFileFormat(PlotExportHardcopyFileFormat.PNG);
    }

    private AutomationBlock find(Simulation sim, String name) {
        SimDriverWorkflow sequence = (SimDriverWorkflow)
            Lookup.byName(sim.get(SimDriverWorkflowManager.class).getObjects(), "sequence", SEQUENCE);
        return Lookup.byName(sequence.getBlocks().getObjects(), "block", name);
    }
}
