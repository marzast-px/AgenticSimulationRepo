package testing;

import common.Lookup;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import star.base.report.Report;
import star.common.FvRepresentation;
import star.common.Simulation;
import star.common.SolverStoppingCriterion;

// Writes what a run did to a JSON file, so that a Python test can check it.
public class RunFacts {

    // Write the facts to a file in the folder of the simulation file.
    public static void write(Simulation sim, String fileName) {
        // Collect the facts. Their order is the order in the file.
        Map<String, Object> facts = new LinkedHashMap<>();
        facts.put("iterations", sim.getSimulationIterator().getCurrentIteration());
        facts.put("cells", cellCount(sim));
        facts.put("criteria", criteria(sim));
        facts.put("reports", reports(sim));

        // Write them as JSON.
        Path file = Path.of(sim.getSessionDir(), fileName);
        try {
            Files.writeString(file, json(facts, "") + "\n");
        } catch (IOException exc) {
            throw new UncheckedIOException("cannot write " + file, exc);
        }
        sim.println("RunFacts: wrote " + file);
    }

    // The number of cells in the volume mesh.
    private static long cellCount(Simulation sim) {
        FvRepresentation mesh = (FvRepresentation) Lookup.byName(
            sim.getRepresentationManager().getObjects(), "representation", FvRepresentation.DEFAULT_NAME);
        return mesh.getCellCount();
    }

    // Each stopping criterion and whether it is satisfied. A satisfied one ended the run.
    private static Map<String, Object> criteria(Simulation sim) {
        Map<String, Object> criteria = new LinkedHashMap<>();
        for (SolverStoppingCriterion criterion : sim.getSolverStoppingCriterionManager().getObjects()) {
            criteria.put(criterion.getPresentationName(), criterion.getIsSatisfied());
        }
        return criteria;
    }

    // The current value of each report, in the units of the report.
    private static Map<String, Object> reports(Simulation sim) {
        Map<String, Object> reports = new LinkedHashMap<>();
        for (Report report : sim.getReportManager().getObjects()) {
            reports.put(report.getPresentationName(), report.getReportMonitorValue());
        }
        return reports;
    }

    // Format a value as JSON. A map is an object. Strings are quoted. Other values print as they are.
    private static String json(Object value, String indent) {
        if (value instanceof Map<?, ?> map) {
            // Print one entry on each line.
            String inner = indent + "  ";
            StringBuilder text = new StringBuilder("{\n");
            int left = map.size();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                text.append(inner).append(quote(entry.getKey().toString())).append(": ")
                    .append(json(entry.getValue(), inner)).append(--left > 0 ? ",\n" : "\n");
            }
            return text.append(indent).append("}").toString();
        }
        if (value instanceof String string) return quote(string);
        return String.valueOf(value);
    }

    private static String quote(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
