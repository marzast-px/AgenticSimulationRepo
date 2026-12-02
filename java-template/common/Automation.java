package common;

import engine.Module;
import java.util.ArrayList;
import java.util.List;
import star.automation.AutomationBlock;
import star.automation.SimDriverWorkflow;
import star.automation.SimDriverWorkflowManager;
import star.common.Simulation;

// One simulation operation sequence: blocks that run in the order declared.
// The case sets the values of the blocks.
public class Automation implements Module {

    private record BlockSpec(Class<? extends AutomationBlock> type, String name) {}

    private String sequenceName;
    private final List<BlockSpec> blocks = new ArrayList<>();

    // Declare the sequence: its name.
    protected void sequence(String name) {
        this.sequenceName = name;
    }

    // Declare a block of the sequence. Blocks run in the order declared.
    protected void block(Class<? extends AutomationBlock> type, String name) {
        blocks.add(new BlockSpec(type, name));
    }

    // Pass 1: create the sequence and its blocks.
    @Override
    public void build(Simulation sim) {
        // Create the sequence. STAR-CCM+ adds a number to its name, so set the name again.
        SimDriverWorkflow sequence = sim.get(SimDriverWorkflowManager.class).createSimDriverWorkflow(sequenceName);
        sequence.setPresentationName(sequenceName);

        // Create each block.
        for (BlockSpec block : blocks) {
            sequence.getBlocks().createBlock(block.type().getName(), block.name());
        }
    }

    // Pass 2: sets nothing. The case overrides this method to set its values.
    @Override
    public void configure(Simulation sim) {}
}
