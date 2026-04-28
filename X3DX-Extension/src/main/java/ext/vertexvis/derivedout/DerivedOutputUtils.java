package ext.vertexvis.derivedout;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import ext.vertexvis.bomexport.action.VertexConfig;

public final class DerivedOutputUtils {

    private DerivedOutputUtils() {}           // no instantiation

    public static List<DerivedOutputFile> collectAllFiles(DerivedOutputsResponse dto) {
        if (dto == null || dto.getMember() == null) {
            return Collections.emptyList();
        }

        return dto.getMember().stream()
                  .map(Member::getDerivedOutputs)
                  .filter(Objects::nonNull)
                  .map(DerivedOutputs::getDerivedOutputfiles)
                  .filter(Objects::nonNull)
                  .flatMap(List::stream)
                  .collect(Collectors.toList());
    }
    
    public static List<DerivedOutputFile> onlyDownloadableCatParts(List<DerivedOutputFile> files, String format) {
       System.out.println("----------------------------------------------------");
       System.out.println(format);    	
       System.out.println("----------------------------------------------------");
    	return files.stream()
                    .filter(DerivedOutputFile::isDownloadable)
                   // .filter(f -> "CATPart".equalsIgnoreCase(f.getFormat()))
                    .filter(f -> format.equalsIgnoreCase(f.getFormat()))
                    .collect(Collectors.toList());
    }
    
    public static List<String> getDerivedOutputObjectID(DerivedOutputsResponse response) {
    	
    	return response.getMember()                     // List<Member>
                .stream()
                .map(Member::getDerivedOutputs)  // → DerivedOutputs (may be null)
                .filter(Objects::nonNull)
                .map(DerivedOutputs::getId)      // → String id
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    	
    }
    
    
}
