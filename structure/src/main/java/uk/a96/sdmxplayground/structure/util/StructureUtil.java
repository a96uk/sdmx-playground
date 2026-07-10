package uk.a96.sdmxplayground.structure.util;

import java.io.OutputStream;
import java.nio.file.Path;
import java.nio.file.Paths;

import io.sdmx.api.sdmx.constants.STRUCTURE_OUTPUT_FORMAT;
import io.sdmx.api.sdmx.manager.output.StructureWriterManager;
import io.sdmx.api.sdmx.model.beans.SdmxBeans;
import io.sdmx.core.sdmx.format.SdmxStructureFormat;
import io.sdmx.core.sdmx.manager.structure.StructureWriterManagerImpl;
import io.sdmx.utils.core.io.PathUtil;

public class StructureUtil {

    /**
     * Writes the file to src/main/resources/[file name]
     */
    public static void writeToFile(SdmxBeans beans, String fileName) {
        Path outputFile = Paths.get("src/main/resources/"+fileName);
        StructureWriterManager swm = new StructureWriterManagerImpl();
        OutputStream out = PathUtil.getOutputStream(outputFile, false);
        swm.writeStructures(beans, new SdmxStructureFormat(STRUCTURE_OUTPUT_FORMAT.SDMX_V3_STRUCTURE_DOCUMENT), out);
    }
}
