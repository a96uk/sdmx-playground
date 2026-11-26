package uk.a96.sdmxplayground.structure.compare;
import io.sdmx.api.io.ReadableDataLocation;
import io.sdmx.api.sdmx.event.SdmxBeansEvent;
import io.sdmx.api.sdmx.model.beans.SdmxBeans;
import io.sdmx.core.sdmx.manager.structure.StructureReaderManagerImpl;
import io.sdmx.format.ml.application.SdmxMLModule;
import io.sdmx.im.beans.SdmxBeansEventImpl;
import io.sdmx.utils.core.io.ReadableDataLocationTmp;

public class CompareStructures {

    public static void main(String[] args) {
        SdmxMLModule.register();
        
        String api1 = "https://registry.sdmx.org/sdmx/v2/structure/*/*/*/*";
        String api2 = "https://sdmxcentral.imf.org/sdmx/v2/structure/*/*/*/*";
        
        SdmxBeans beans1 = build(api1);
        SdmxBeans beans2 = build(api2);
        
        SdmxBeansEvent event = new SdmxBeansEventImpl(beans1, beans2);
        
        printBeans("Additions", event.getAdditions());
        printBeans("Modifications", event.getModification());
        printBeans("Deletions", event.getDeletions());
    }
    
    private static SdmxBeans build(String url) {
        System.out.println("Get structures from URL: "+url);
        ReadableDataLocation rdl = new ReadableDataLocationTmp(url);
        SdmxBeans beans = new StructureReaderManagerImpl().parseStructures(rdl);
        System.out.println("Structures Count: "+beans.getAllMaintainables().size());
        return beans;
    }
    
    private static void printBeans(String title, SdmxBeans beans) {
        System.out.println(title);
        if(beans.getAllMaintainables().isEmpty()) {
            System.out.println("[none]");
        } else {
            beans.getAllMaintainables().forEach(e-> System.out.println(e.getUrn()));
        }
    }
    
}
