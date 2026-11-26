package uk.a96.sdmxplayground.structure.large;

import java.util.Iterator;

import io.sdmx.api.sdmx.model.beans.SdmxBeans;
import io.sdmx.api.sdmx.model.beans.codelist.CodeBean;
import io.sdmx.api.sdmx.model.beans.codelist.CodelistBean;
import io.sdmx.api.sdmx.model.mutable.base.HierarchyMutableBean;
import io.sdmx.api.sdmx.model.mutable.reference.CodeRefMutableBean;
import io.sdmx.format.ml.application.SdmxMLModule;
import io.sdmx.im.beans.container.SdmxBeansImpl;
import io.sdmx.im.mutable.codelist.HierarchyMutableBeanImpl;
import io.sdmx.im.mutable.reference.CodeRefMutableBeanImpl;
import uk.a96.sdmxplayground.structure.util.StructureUtil;

public class Hierarchy {

    public static void main(String[] args) {
        SdmxMLModule.register();

        int codes  = 100000;
        int depth = 3;            // number of levels in each tree, including the root (1 = flat list)
        int childrenPerCode = 5;  // number of child codes added to each non-leaf code
        String agency = "SDMX";
        String clId = "CL_TEST";
        String version = "1.0.0";
        String fileOut = "large_hierarchy.xml";
        CodelistBean cl = Codelist.buildLargeCodelist();
        SdmxBeans beans = new SdmxBeansImpl();
        HierarchyMutableBean mutable = new HierarchyMutableBeanImpl();
        mutable.setAgencyId(agency);
        mutable.setId(clId);
        mutable.setVersion(version);
        mutable.addName("en", "Large Hierarchy: "+codes+ " codes, depth "+depth+", "+childrenPerCode+" children per code");

        // Each code from the codelist is used exactly once, so the codelist is consumed
        // sequentially: a root, then its descendants (depth first), then the next root, etc.
        // When the codelist runs out, the last tree may be incomplete.
        Iterator<CodeBean> codeIt = cl.getItems().iterator();
        int roots = 0;
        while(codeIt.hasNext()) {
            mutable.addHierarchicalCodeBean(buildCodeRef(codeIt, 1, depth, childrenPerCode));
            roots++;
        }
        System.out.println("Built hierarchy with " + roots + " root codes");

        beans.addIdentifiable(mutable.getImmutableInstance());
        StructureUtil.writeToFile(beans, fileOut);
    }

    /**
     * Creates a hierarchical code for the next code in the iterator, and recursively adds
     * childrenPerCode children until the tree reaches maxDepth levels (or codes run out).
     */
    private static CodeRefMutableBean buildCodeRef(Iterator<CodeBean> codeIt, int level, int maxDepth, int childrenPerCode) {
        CodeBean code = codeIt.next();
        CodeRefMutableBean codeRef = new CodeRefMutableBeanImpl();
        codeRef.setId(code.getId());
        codeRef.setCodeReference(code.asReference());
        if(level < maxDepth) {
            for(int i = 0; i < childrenPerCode && codeIt.hasNext(); i++) {
                codeRef.addCodeRef(buildCodeRef(codeIt, level + 1, maxDepth, childrenPerCode));
            }
        }
        return codeRef;
    }
}
