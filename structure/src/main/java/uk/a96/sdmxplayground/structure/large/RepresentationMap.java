package uk.a96.sdmxplayground.structure.large;
import java.util.ArrayList;
import java.util.List;

import io.sdmx.api.sdmx.model.beans.SdmxBeans;
import io.sdmx.api.sdmx.model.beans.codelist.CodelistBean;
import io.sdmx.api.sdmx.model.mutable.codelist.CodelistMutableBean;
import io.sdmx.api.sdmx.model.mutable.mapping.v3.IMappedRelationshipMutableBean;
import io.sdmx.format.ml.application.SdmxMLModule;
import io.sdmx.im.beans.container.SdmxBeansImpl;
import io.sdmx.im.mutable.codelist.CodelistMutableBeanImpl;
import io.sdmx.im.mutable.mapping.v3.RepresentationMapMutableBean;
import uk.a96.sdmxplayground.structure.util.StructureUtil;

/**
 * Creates a large representation map with SOURCE_CODELISTS number of source codelists, mapping to one target codelist
 * 
 * Each Codelist has MAX_CODES number of codes, with the representation map having the same number of mapped relationships
 * where the first code from each codelist maps to the first code of the target codelist (and so on for all codes).
 * 
 * Writes the output to two files, one containing the codelists, one containing the representation map
 */
public class RepresentationMap {
    final static int MAX_CODES = 1000000;
    final static int SOURCE_CODELISTS = 5;
    
    
    public static void main(String[] args) {
        SdmxMLModule.register();
        List<CodelistBean> sourceCodelists = new ArrayList<>();
        
        for(int i=0; i < SOURCE_CODELISTS; i++) {
            sourceCodelists.add(createCodelist("C"+i, MAX_CODES));
        }
        CodelistBean targetCodelist = createCodelist("T", MAX_CODES);
        
        RepresentationMapMutableBean repMap = new RepresentationMapMutableBean();
        repMap.setAgencyId("SDMX");
        repMap.setId("RM");
        repMap.addName("en", "RM");
        repMap.setVersion("1.2.0");
        sourceCodelists.forEach(cl -> repMap.addSourceRef(cl.asReference()));
        repMap.addTargetRef(targetCodelist.asReference());
        
        for(int i=0; i < MAX_CODES; i++) {
            final int idx = i;
            IMappedRelationshipMutableBean mr = repMap.addMappedRelationship();
            sourceCodelists.forEach(c -> mr.addSourceValue().setValue(c.getItems().get(idx).getId()));
            mr.addTargetValue(targetCodelist.getItems().get(idx).getId());
        }
        
        SdmxBeans codelists = new SdmxBeansImpl(sourceCodelists);
        codelists.addIdentifiable(targetCodelist);
        
        StructureUtil.writeToFile(codelists, "1847_1m_codelists.xml");
        StructureUtil.writeToFile(new SdmxBeansImpl(repMap.getImmutableInstance()), "1847_1m_repmap.xml");
        
    }
    
    private static CodelistBean createCodelist(String prefix, int maxSize) {
        CodelistMutableBean clMutable = new CodelistMutableBeanImpl();
        clMutable.setAgencyId("SDMX");
        clMutable.addName("en", prefix);
        clMutable.setId("CL_"+prefix);
        clMutable.setVersion("1.2.0");
        for(int i=0; i < maxSize; i++) {
            clMutable.createItem(prefix+"_"+i, "Code "+i);
        }
        return clMutable.getImmutableInstance();
    }

}
