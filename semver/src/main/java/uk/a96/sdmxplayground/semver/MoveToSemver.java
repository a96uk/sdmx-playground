package uk.a96.sdmxplayground.semver;

import java.io.OutputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import io.sdmx.api.io.ReadableDataLocation;
import io.sdmx.api.sdmx.builder.IBeansBuilder;
import io.sdmx.api.sdmx.constants.STRUCTURE_OUTPUT_FORMAT;
import io.sdmx.api.sdmx.manager.output.StructureWriterManager;
import io.sdmx.api.sdmx.model.beans.SdmxBeans;
import io.sdmx.api.sdmx.model.beans.base.ISdmxVersion;
import io.sdmx.api.sdmx.model.beans.base.IURNSingle;
import io.sdmx.api.sdmx.model.beans.base.MaintainableBean;
import io.sdmx.api.sdmx.model.beans.reference.IDirectCrossReferenceBean;
import io.sdmx.api.sdmx.model.mutable.base.MaintainableMutableBean;
import io.sdmx.core.sdmx.api.manager.structure.StructureReaderManager;
import io.sdmx.core.sdmx.format.SdmxStructureFormat;
import io.sdmx.core.sdmx.manager.structure.StructureReaderManagerImpl;
import io.sdmx.core.sdmx.manager.structure.StructureWriterManagerImpl;
import io.sdmx.format.json.application.SdmxJsonModule;
import io.sdmx.format.ml.application.SdmxMLModule;
import io.sdmx.im.beans.builder.StandardBeanBuilder;
import io.sdmx.im.beans.container.SdmxBeansImpl;
import io.sdmx.utils.core.io.PathUtil;
import io.sdmx.utils.core.io.ReadableDataLocationTmp;
import io.sdmx.utils.sdmx.xs.SdmxVersion;

/**
 * Upgrades two part versioned structures in the Structures.xml file (under src/main/resources) to a three part (semver) versioned structure
 * written to src/main/resources/Upgraded.xml.  All cross references are updated.
 */
public class MoveToSemver {
    //Change reference to latest minor, i.e. 1.3+.0, if false changes to absolute i.e. 1.3.0
    boolean ref2LatestMinor = true;

    public static void main(String[] args) {
        SdmxJsonModule.register();
        SdmxMLModule.register();
        new MoveToSemver().runCompare();
    }

    public void runCompare() {
        SdmxBeans beans = build("Structures.xml");
        SdmxBeans upgradedBeans = upgradeToSemver(beans);
        writeToFile(upgradedBeans);
    }


    public void writeToFile(SdmxBeans beans) {
        Path outputFile = Paths.get("src/main/resources/Upgraded.xml");
        StructureWriterManager swm = new StructureWriterManagerImpl();
        OutputStream out = PathUtil.getOutputStream(outputFile, false);
        swm.writeStructures(beans, new SdmxStructureFormat(STRUCTURE_OUTPUT_FORMAT.SDMX_V3_STRUCTURE_DOCUMENT), out);
    }

    private SdmxBeans build(String file) {
        IBeansBuilder builder = StandardBeanBuilder.INSTANCE;
        StructureReaderManager srm = new StructureReaderManagerImpl(builder);
        ReadableDataLocation rdl = new ReadableDataLocationTmp("src/main/resources/"+file);
        try {
            return srm.parseStructures(rdl);
        } finally {
            rdl.close();
        }
    }

    private SdmxBeans upgradeToSemver(SdmxBeans beans) {
        SdmxBeans upgraded = new SdmxBeansImpl();

        Set<IURNSingle<? extends MaintainableBean>> toUpgrade = new HashSet<>();

        //Upgrade Versions
        Map<MaintainableBean, MaintainableMutableBean> upgradedMap = new HashMap<>();
        for(MaintainableBean maint : beans.getAllMaintainables()) {
            if(maint.getVersion().isTwoPart()) {
                MaintainableMutableBean mutable = maint.getMutableInstance();
                ISdmxVersion twoPartVersion = maint.getVersion();
                ISdmxVersion upgradedVersion = SdmxVersion.getInstance(twoPartVersion.getMajor(), twoPartVersion.getMinor(), 0);
                mutable.setVersion(upgradedVersion);
                upgradedMap.put(maint, mutable);
            }
        }

        //Upgrade References
        for(MaintainableBean maint : beans.getAllMaintainables()) {
            boolean upgrade = false;
            for(IDirectCrossReferenceBean<?> ref : maint.getCrossReferences()) {
                if(ref.getReference().getVersion().isTwoPart()) {
                    upgrade = true;
                    break;
                }
            }
            if(upgrade) {
                MaintainableMutableBean mutable = upgradedMap.get(maint);
                if(mutable == null) {
                    mutable = maint.getMutableInstance();
                    upgradedMap.put(maint, mutable);
                }

                mutable.getStructureReferences().forEach(ref-> {
                    if(ref.getVersion().isTwoPart()) {
                        ISdmxVersion version = ref.getVersion().getMaxVersion();
                        String latestMinor = version.getMajor()+"."+version.getMinor()+"+.0";
                        
                        if(ref2LatestMinor) {
                            //Change reference to latest minor, i.e. 1.3+.0
                            ref.setVersion(latestMinor);
                        } else {
                            //Change reference to a fixed version i.e. 1.3.0
                            ref.setVersion(SdmxVersion.getInstance(version.getMajor(), version.getMinor(), 0).toString());
                        }
                        
                        
                    }
                });
            }
        }
        upgradedMap.forEach((k,v) -> {
            upgraded.addIdentifiable(v.getImmutableInstance());
        });

        return upgraded;
    }

}
