package uk.a96.sdmxplayground.structure.iso20022;
import java.util.ArrayList;
import java.util.List;

import io.sdmx.api.io.ReadableDataLocation;
import io.sdmx.api.sdmx.model.beans.SdmxBeans;
import io.sdmx.api.sdmx.model.mutable.codelist.CodeMutableBean;
import io.sdmx.api.sdmx.model.mutable.codelist.CodelistMutableBean;
import io.sdmx.format.ml.application.SdmxMLModule;
import io.sdmx.im.beans.container.SdmxBeansImpl;
import io.sdmx.im.mutable.codelist.CodeMutableBeanImpl;
import io.sdmx.im.mutable.codelist.CodelistMutableBeanImpl;
import io.sdmx.utils.core.io.ReadableDataLocationTmp;
import io.sdmx.utils.core.xml.StaxReader;
import uk.a96.sdmxplayground.structure.util.StructureUtil;

/**
 * Reads the ISO20022 eRpository file to extract the CodeSets and convert into SDMX Codelists.
 * 
 * Writes the file as SDMX to src/main/resources/[output file name]
 * 
 * Format of input XML
 * 
   <topLevelDictionaryEntry xsi:type="iso20022:CodeSet" xmi:id="_7K32gROEEfC1ZfCQz0xB3g" previousVersion="_SBhCMJmMEee_M7tURHTZTQ" name="ATICAPartyType1Code" definition="Type of entity acting as a Payment Initiation Service Provider." registrationStatus="Registered" trace="_ZyoVs9p-Ed-ak6NoX_4Aeg_-359397827">
     <code xmi:id="_7SPp0ROEEfC1ZfCQz0xB3g" previousVersion="_UUqwkZmMEee_M7tURHTZTQ" name="Acceptor" registrationStatus="Provisionally Registered"/>
     <code xmi:id="_OC03sT15EfCQAqQ9lolFUg" name="AcquirerProcessor" registrationStatus="Provisionally Registered"/>
     <code xmi:id="_hh6toT15EfCQAqQ9lolFUg" name="PaymentServiceProvider" registrationStatus="Provisionally Registered"/>
   </topLevelDictionaryEntry>
 */
public class ISO2022ERpositoryCodeSets {
    private static String eRepostioryFile = "eRepository_ISO20022_20260626.iso20022";
    private static String outputFileName = "ISO20022_CodeSets.xml";
    
    public static void main(String[] args) {
        SdmxMLModule.register();
        SdmxBeans beans = readXML();
        StructureUtil.writeToFile(beans, outputFileName);
    }

    private static SdmxBeans readXML() {
        String xmlLocation = eRepostioryFile;
        StaxReader reader = new StaxReader(obtainStream(xmlLocation));
        SdmxBeans returnBeans = new SdmxBeansImpl();
        while(reader.moveNextStartNode()) {
            if(reader.getElementName().equals("topLevelDictionaryEntry") &&
                    reader.getAttributeValue("type").equals("iso20022:CodeSet")) {
                processCodelist(reader, returnBeans);
            }
        }

        return returnBeans;
    }

    private static void processCodelist(StaxReader reader, SdmxBeans beans) {
        String clName = reader.getAttributeValue("name");
        String clDescription = reader.getAttributeValue("definition");
        List<CodeMutableBean> codes = processCodes(reader);
        if(!codes.isEmpty()) {
            CodelistMutableBean cl = new CodelistMutableBeanImpl();
            cl.setAgencyId("ISO20022.INT");
            cl.setId(clName);
            cl.addName("en", clName);
            cl.addDescription("en", clDescription);
            cl.setVersion("1.0.0");
            cl.setItems(codes);
            beans.addIdentifiable(cl.getImmutableInstance());
        }
    }

    private static List<CodeMutableBean> processCodes(StaxReader reader) {
        List<CodeMutableBean> codes = new ArrayList<>();
        while(reader.moveNextNode()) {
            if(reader.isStartElement()) {
                String registrationStatus = reader.getAttributeValue("registrationStatus");
                if(registrationStatus != null && registrationStatus.equals("Registered")) {
                    String name = reader.getAttributeValue("name");
                    String description = reader.getAttributeValue("definition");
                    String codeId = reader.getAttributeValue("codeName");
                    CodeMutableBean code = new CodeMutableBeanImpl();
                    codeId = codeId == null ? name : codeId;
                    code.setId(codeId);
                    code.addName("en", codeId);
                    code.addDescription("en", description);
                    codes.add(code);
                }
            } else if(reader.getElementName().equals("topLevelDictionaryEntry")) {
                break;
            }
        }
        return codes;
    }

    private static ReadableDataLocation obtainStream(String xmlLocation) {
        return new ReadableDataLocationTmp(xmlLocation);
    }
}
