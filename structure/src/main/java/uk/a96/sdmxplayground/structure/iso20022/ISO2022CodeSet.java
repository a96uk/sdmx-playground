package uk.a96.sdmxplayground.structure.iso20022;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import io.sdmx.api.date.PeriodContents;
import io.sdmx.api.date.PeriodsContainer;
import io.sdmx.api.date.SdmxPeriod;
import io.sdmx.api.sdmx.manager.structure.ISemanticVersionManager;
import io.sdmx.api.sdmx.model.beans.SdmxBeans;
import io.sdmx.api.sdmx.model.beans.base.ISdmxVersion;
import io.sdmx.api.sdmx.model.beans.codelist.CodelistBean;
import io.sdmx.api.sdmx.model.mutable.codelist.CodeMutableBean;
import io.sdmx.api.sdmx.model.mutable.codelist.CodelistMutableBean;
import io.sdmx.core.sdmx.manager.structure.SemanticVersionManager;
import io.sdmx.utils.core.date.PeriodObjectContents;
import io.sdmx.utils.core.date.PeriodsContainerImpl;

/**
 * Holds the Codelist definition, and allows Codes to be added with a validity period,
 * buildCodelists method calculates the historical evolution of the Codelist by determining which Codes
 * appear in the initial version of the Codelist, and subsequent Codelists that follow - each iteration of the Codelist
 * has a new Version number calculated from the last, based on the level of change, for example a deleted Code
 * forces a major version increment whilst a new Code is a minor version increment.
 */
public class ISO2022CodeSet {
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
