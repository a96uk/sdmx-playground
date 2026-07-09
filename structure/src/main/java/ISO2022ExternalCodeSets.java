import java.io.OutputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import io.sdmx.api.csv.CellReaderEngine;
import io.sdmx.api.date.PeriodContents;
import io.sdmx.api.date.PeriodsContainer;
import io.sdmx.api.date.SdmxPeriod;
import io.sdmx.api.io.ReadableDataLocation;
import io.sdmx.api.sdmx.constants.STRUCTURE_OUTPUT_FORMAT;
import io.sdmx.api.sdmx.manager.output.StructureWriterManager;
import io.sdmx.api.sdmx.manager.structure.ISemanticVersionManager;
import io.sdmx.api.sdmx.model.beans.SdmxBeans;
import io.sdmx.api.sdmx.model.beans.base.ISdmxVersion;
import io.sdmx.api.sdmx.model.beans.codelist.CodelistBean;
import io.sdmx.api.sdmx.model.mutable.codelist.CodeMutableBean;
import io.sdmx.api.sdmx.model.mutable.codelist.CodelistMutableBean;
import io.sdmx.core.sdmx.format.SdmxStructureFormat;
import io.sdmx.core.sdmx.manager.structure.SemanticVersionManager;
import io.sdmx.core.sdmx.manager.structure.StructureWriterManagerImpl;
import io.sdmx.format.ml.application.SdmxMLModule;
import io.sdmx.format.xlsx.engine.data.ExcelWorkbookReaderEngine;
import io.sdmx.im.beans.container.SdmxBeansImpl;
import io.sdmx.im.mutable.codelist.CodeMutableBeanImpl;
import io.sdmx.im.mutable.codelist.CodelistMutableBeanImpl;
import io.sdmx.utils.core.date.PeriodObjectContents;
import io.sdmx.utils.core.date.PeriodsContainerImpl;
import io.sdmx.utils.core.date.SdmxPeriodImpl;
import io.sdmx.utils.core.io.PathUtil;
import io.sdmx.utils.core.io.ReadableDataLocationTmp;
import io.sdmx.utils.core.object.ObjectUtil;

/**
 * Convert ISO2022 External Code Sets into SDMX Codelists
 */
public class ISO2022ExternalCodeSets {
    private static final String baseLocation = "src/main/resources/";

    public static void main(String[] args) {
        SdmxMLModule.register();

        SdmxBeans beans = readExcel();
        writeToFile(beans, "ISO20022_ExternalCodeSets_Versions.xml");
    }

    private static class ISO2022CodeSet {
        private CodelistMutableBean codelist;
        private PeriodsContainer<Set<CodeMutableBean>> codeContainer;

        public ISO2022CodeSet(CodelistMutableBean codelist) {
            this.codelist = codelist;
            this.codelist.setVersion("1.0.0");
            //Create Container with Default values for all periods
            PeriodContents<Set<CodeMutableBean>> contents = new PeriodObjectContents<CodeMutableBean>();
            codeContainer = new PeriodsContainerImpl<>(contents);
        }


        public void addCode(SdmxPeriod validityPeriod, CodeMutableBean code) {
            codeContainer.addContents(Set.of(code), validityPeriod);
        }

        public void buildCodelists(SdmxBeans beans) {
            ISemanticVersionManager versionManager = new SemanticVersionManager(beans);


            CodelistBean previousCodelist = null;
            Set<SdmxPeriod> sortedPeriods = new TreeSet<>(codeContainer.getPeriods());
            for(SdmxPeriod p : sortedPeriods) {
                Set<CodeMutableBean> codes = codeContainer.getContents(p);
                //Sort the set by ID
                List<CodeMutableBean> sortedCodes = new ArrayList<>(codes);
                sortedCodes.sort((o1, o2) -> o1.getId().compareTo(o2.getId()));
                if(sortedCodes.isEmpty()) {
                    continue;
                }
                codelist.setItems(sortedCodes);
                CodelistBean nextVersion = codelist.getImmutableInstance();

                if(previousCodelist != null) {
                    ISdmxVersion versionChange = versionManager.determineMinVersionChange(previousCodelist, nextVersion);
                    codelist.setVersion(versionChange);
                    nextVersion = codelist.getImmutableInstance();
                }
                beans.addIdentifiable(nextVersion);
                previousCodelist = nextVersion;
            }
        }
    }


    public static void writeToFile(SdmxBeans beans, String fileName) {
        Path outputFile = Paths.get("src/main/resources/"+fileName);
        StructureWriterManager swm = new StructureWriterManagerImpl();
        OutputStream out = PathUtil.getOutputStream(outputFile, false);
        swm.writeStructures(beans, new SdmxStructureFormat(STRUCTURE_OUTPUT_FORMAT.SDMX_V3_STRUCTURE_DOCUMENT), out);
    }

    private static SdmxBeans readExcel() {
        CellReaderEngine cellReader = obtainReader("1Q2026_externalcodesets_v1.xlsx");

        Map<String, ISO2022CodeSet> definitions = null;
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

    private static Map<String, ISO2022CodeSet> readCodeSetDefinitions(CellReaderEngine cellReader) {
        Map<String, ISO2022CodeSet> definitions = new HashMap<>();
        cellReader.moveNextRow(true); //Skip the header row
        while(cellReader.moveNextRow(true)) {
            String id = cellReader.getValue(0);
            String name = cellReader.getValue(1);
            CodelistMutableBean mutable = new CodelistMutableBeanImpl();
            mutable.setId(id);
            mutable.setAgencyId("ISO20022");
            mutable.addName("en", id);
            mutable.addDescription("en", name);
            definitions.put(id, new ISO2022CodeSet(mutable));
        }
        return definitions;
    }

    private static SdmxBeans readCodeSets(CellReaderEngine cellReader, Map<String, ISO2022CodeSet> definitions) {
        cellReader.moveNextRow(true); //Skip the header row
        while(cellReader.moveNextRow(true)) {
            String codelistId = cellReader.getValue(0).trim();
            ISO2022CodeSet cl = definitions.get(codelistId);
            if(cl == null) {
                System.err.println("No Codelist with ID: "+codelistId);
                continue;
            }
            String codeId = cellReader.getValue(1).trim();
            String codeName = cellReader.getValue(2).trim();
            String codeDescription = cellReader.getValue(3).trim();
            String requester = cellReader.getValue(4).trim();
            String status = cellReader.getValue(5).trim();
            String validTo = null;
            if(status.equals("Obsolete")) {
                validTo = cellReader.getValue(6).trim();
            }
            String validFrom = cellReader.getValue(7).trim();

            CodeMutableBean code = new CodeMutableBeanImpl();
            code.setId(codeId);
            code.addName("en", codeName);
            code.addDescription("en", codeDescription);

            if(requester.length() > 0) {
                code.addAnnotation(requester, "Requester", null);
            }
            SdmxPeriod period;
            if(ObjectUtil.validString(validFrom)) {
                period = SdmxPeriodImpl.instance(validFrom, validTo);
            } else {
                period = SdmxPeriodImpl.ALL_PERIODS;
            }
            cl.addCode(period, code);
        }
        SdmxBeans beans = new SdmxBeansImpl();
        definitions.values().forEach(cl-> {
            cl.buildCodelists(beans);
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
