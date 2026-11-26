package uk.a96.sdmxplayground.structure.large;

import io.sdmx.api.sdmx.model.beans.SdmxBeans;
import io.sdmx.api.sdmx.model.beans.codelist.CodelistBean;
import io.sdmx.api.sdmx.model.mutable.codelist.CodeMutableBean;
import io.sdmx.api.sdmx.model.mutable.codelist.CodelistMutableBean;
import io.sdmx.format.ml.application.SdmxMLModule;
import io.sdmx.im.beans.container.SdmxBeansImpl;
import io.sdmx.im.mutable.codelist.CodeMutableBeanImpl;
import io.sdmx.im.mutable.codelist.CodelistMutableBeanImpl;
import uk.a96.sdmxplayground.structure.util.StructureUtil;

public class Codelist {


    public static void main(String[] args) {
        SdmxMLModule.register();
        String fileOut = "large_codelist.xml";

        SdmxBeans beans = new SdmxBeansImpl();
        beans.addIdentifiable(buildLargeCodelist());
        StructureUtil.writeToFile(beans, fileOut);
    }
    
    public static CodelistBean buildLargeCodelist() {
        int codes  = 100000;
        String agency = "SDMX";
        String clId = "CL_TEST";
        String version = "1.0.0";
        CodelistMutableBean mutable = new CodelistMutableBeanImpl();
        mutable.setAgencyId(agency);
        mutable.setId(clId);
        mutable.setVersion(version);
        mutable.addName("en", "Large Codelist: "+codes+ " codes");
        for(int codeIdx=0; codeIdx < codes; codeIdx++) {
            CodeMutableBean code = new CodeMutableBeanImpl();
            code.setId("CODE_"+codeIdx);
            code.addName("en", "Code "+codeIdx);
            mutable.addItem(code);
        }
        return mutable.getImmutableInstance();
    }
}
