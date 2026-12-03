package common;

import engine.Module;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import star.common.Simulation;
import star.vis.Displayer;
import star.vis.DisplayerManager;
import star.vis.Scene;

// Scenes, and the displayers in them: scalar, vector and part displayers.
// The case sets what each displayer shows.
public class Scenes implements Module {

    private record DisplayerSpec(
        String sceneName, String name, BiFunction<DisplayerManager, String, Displayer> create) {}

    private final List<String> sceneNames = new ArrayList<>();
    private final List<DisplayerSpec> displayers = new ArrayList<>();

    // Declare a scene: its name.
    protected void scene(String name) {
        sceneNames.add(name);
    }

    // Declare a scalar displayer in a scene.
    protected void scalarDisplayer(String sceneName, String name) {
        displayers.add(new DisplayerSpec(sceneName, name, DisplayerManager::createScalarDisplayer));
    }

    // Declare a vector displayer in a scene.
    protected void vectorDisplayer(String sceneName, String name) {
        displayers.add(new DisplayerSpec(sceneName, name, DisplayerManager::createVectorDisplayer));
    }

    // Declare a part displayer in a scene.
    protected void partDisplayer(String sceneName, String name) {
        displayers.add(new DisplayerSpec(sceneName, name, DisplayerManager::createPartDisplayer));
    }

    // Pass 1: create each scene, then the displayers in it.
    // The initialize calls are deprecated, but STAR-CCM+ still records them in macros.
    @Override
    @SuppressWarnings("deprecation")
    public void build(Simulation sim) {
        // Create each scene. STAR-CCM+ may add a number to its name, so set the name again.
        for (String name : sceneNames) {
            Scene scene = sim.getSceneManager().createScene(name);
            scene.setPresentationName(name);
            scene.initializeAndWait();
        }

        // Create each displayer in its scene.
        for (DisplayerSpec spec : displayers) {
            Scene scene = (Scene) Lookup.byName(sim.getSceneManager().getObjects(), "scene", spec.sceneName());
            Displayer displayer = spec.create().apply(scene.getDisplayerManager(), spec.name());
            displayer.setPresentationName(spec.name());
            displayer.initialize();
        }
    }

    // Pass 2: sets nothing. The case overrides this method to set its values.
    @Override
    public void configure(Simulation sim) {}
}
