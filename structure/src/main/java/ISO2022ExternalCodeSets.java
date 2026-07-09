import java.io.OutputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

import io.sdmx.api.csv.CellReaderEngine;
import io.sdmx.api.io.ReadableDataLocation;
import io.sdmx.api.sdmx.constants.STRUCTURE_OUTPUT_FORMAT;
import io.sdmx.api.sdmx.manager.output.StructureWriterManager;
import io.sdmx.api.sdmx.model.beans.SdmxBeans;
import io.sdmx.api.sdmx.model.mutable.codelist.CodeMutableBean;
import io.sdmx.api.sdmx.model.mutable.codelist.CodelistMutableBean;
import io.sdmx.core.sdmx.format.SdmxStructureFormat;
import io.sdmx.core.sdmx.manager.structure.StructureWriterManagerImpl;
import io.sdmx.format.ml.application.SdmxMLModule;
import io.sdmx.format.xlsx.engine.data.ExcelWorkbookReaderEngine;
import io.sdmx.im.beans.container.SdmxBeansImpl;
import io.sdmx.im.mutable.codelist.CodeMutableBeanImpl;
import io.sdmx.im.mutable.codelist.CodelistMutableBeanImpl;
import io.sdmx.utils.core.io.PathUtil;
import io.sdmx.utils.core.io.ReadableDataLocationTmp;

/**
 * Convert ISO2022 External Code Sets into SDMX Codelists
 */
public class ISO2022ExternalCodeSets {
    private static final String baseLocation = "src/main/resources/";

    public static void main(String[] args) {
        SdmxMLModule.register();

        SdmxBeans beans = readExcel();
        writeToFile(beans, "ISO20022_ExternalCodeSets.xml");
    }

    public static void writeToFile(SdmxBeans beans, String fileName) {
        Path outputFile = Paths.get("src/main/resources/"+fileName);
        StructureWriterManager swm = new StructureWriterManagerImpl();
        OutputStream out = PathUtil.getOutputStream(outputFile, false);
        swm.writeStructures(beans, new SdmxStructureFormat(STRUCTURE_OUTPUT_FORMAT.SDMX_V3_STRUCTURE_DOCUMENT), out);
    }
    
    private static SdmxBeans readExcel() {
        CellReaderEngine cellReader = obtainReader("1Q2026_externalcodesets_v1.xlsx");

        Map<String, CodelistMutableBean> definitions = null;
        while(cellReader.moveNextWorkSheet()) {
            String sheetName = cellReader.getSheetName();
            System.out.println("Worksheet: "+sheetName);
            if(sheetName.equals("CodeSetsDefinition")) {
                System.out.println("Read CodeSetDefinitions");
                definitions = readCodeSetDefinitions(cellReader);
                System.out.println(definitions.size() + " CodeSetDefinitions");
            } else if(sheetName.equals("AllCodeSets")) {
                if(definitions == null) {
                    throw new IllegalArgumentException("Worksheet 'CodeSetsDefinition' must be positioned before 'AllCodeSets' in the Excel file");
                }
                return readCodeSets(cellReader, definitions);
            }
        }
        throw new IllegalArgumentException("AllCodeSets Worksheet not present");
    }

    private static Map<String, CodelistMutableBean> readCodeSetDefinitions(CellReaderEngine cellReader) {
        Map<String, CodelistMutableBean> definitions = new HashMap<>();
        cellReader.moveNextRow(true); //Skip the header row
        while(cellReader.moveNextRow(true)) {
            String id = cellReader.getValue(0);
            String name = cellReader.getValue(1);
            CodelistMutableBean mutable = new CodelistMutableBeanImpl();
            mutable.setId(id);
            mutable.setAgencyId("ISO20022");
            mutable.setVersion("1.0.0");
            mutable.addName("en", name);
            mutable.addDescription("en", name);
            definitions.put(id, mutable);
        }
        return definitions;
    }

    private static SdmxBeans readCodeSets(CellReaderEngine cellReader, Map<String, CodelistMutableBean> definitions) {
        cellReader.moveNextRow(true); //Skip the header row
        while(cellReader.moveNextRow(true)) {
            String codelistId = cellReader.getValue(0).trim();
            CodelistMutableBean cl = definitions.get(codelistId);
            if(cl == null) {
                System.err.println("No Codelist with ID: "+codelistId);
                continue;
            }
            String codeId = cellReader.getValue(1).trim();
            String codeName = cellReader.getValue(2).trim();
            String codeDescription = cellReader.getValue(3).trim();
            String requester = cellReader.getValue(4).trim();
            String status = cellReader.getValue(5).trim();
            if(status.equals("Obsolete")) {
                //For now skip the obsolete codes
                continue;
            }
            String validFrom = cellReader.getValue(7).trim();

            CodeMutableBean code = new CodeMutableBeanImpl();
            code.setId(codeId);
            code.addName("en", codeName);
            code.addDescription("en", codeDescription);
            if(validFrom.length() > 0) {
                //Wait until SDMX 3.2
                //code.setStartDate(SdmxDateImpl.getSdmxDate(validFrom));
            }
            if(requester.length() > 0) {
                code.addAnnotation(requester, "Requester", null);
            }
            cl.addItem(code);
        }
        SdmxBeans beans = new SdmxBeansImpl();
        definitions.values().forEach(cl-> {
            beans.addIdentifiable(cl.getImmutableInstance());
        });
        return beans;
    }

    private static CellReaderEngine obtainReader(String excelLocation) {
        ReadableDataLocation rdl = obtainStream(excelLocation);
        try {
            return new ExcelWorkbookReaderEngine(rdl);
        } catch (Exception e) {
            throw new IllegalArgumentException("Unable to read Excel:" +excelLocation);
        }
    }

    private static ReadableDataLocation obtainStream(String excelLocation) {
        String uri = baseLocation + excelLocation;
        return new ReadableDataLocationTmp(uri);
    }
}
