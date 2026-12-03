package testing;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;
import star.common.Simulation;
import star.common.SimulationSummaryXmlReporter;

// Writes the setup of a simulation as XML, so that a test can compare it with a reference.
public class SetupXml {

    // Parts of the STAR-CCM+ summary that are not setup. They differ between machines and runs.
    // Each path starts below the root element.
    private static final List<String> SKIPPED = List.of(
        "SessionSummary",                      // date, file path
        "SoftwareSummary",                     // version
        "HardwareSummary",                     // host name
        "Solution",                            // iterations and times of a run
        "Simulation/Tools/MaterialDatabases",  // the same in every simulation, and large
        "Simulation/Tools/RenderingMaterials", // the same in every simulation, and large
        "Simulation/Tools/Environments");      // paths to files of the STAR-CCM+ install

    // Write the setup to a file in the folder of the simulation file.
    public static void write(Simulation sim, String fileName) {
        Path summary = null;
        try {
            // Let STAR-CCM+ write its XML summary to a temporary file.
            summary = Files.createTempFile("summary", ".xml");
            new SimulationSummaryXmlReporter().report(sim, summary.toString());

            // Remove the parts that are not setup.
            Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(summary.toFile());
            for (String path : SKIPPED) remove(document.getDocumentElement(), path);

            // Write the rest with one element on each line.
            Path file = Path.of(sim.getSessionDir(), fileName);
            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
            transformer.transform(new DOMSource(document), new StreamResult(file.toFile()));
            sim.println("SetupXml: wrote " + file);
        } catch (IOException | ParserConfigurationException | SAXException | TransformerException exc) {
            throw new IllegalStateException("cannot write the setup XML: " + exc, exc);
        } finally {
            deleteQuietly(summary);
        }
    }

    // Remove the element at a path of tag names. A path that is not there is ignored.
    private static void remove(Node root, String path) {
        Node node = root;
        for (String tag : path.split("/")) {
            node = child(node, tag);
            if (node == null) return;
        }
        node.getParentNode().removeChild(node);
    }

    private static Node child(Node parent, String tag) {
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (tag.equals(node.getNodeName())) return node;
        }
        return null;
    }

    private static void deleteQuietly(Path file) {
        if (file == null) return;
        try {
            Files.deleteIfExists(file);
        } catch (IOException exc) {
            // The file is in the temporary folder. The system cleans it up.
        }
    }
}
