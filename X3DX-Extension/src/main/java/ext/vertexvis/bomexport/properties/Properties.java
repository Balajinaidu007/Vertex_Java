package ext.vertexvis.bomexport.properties;
/*
 * 
 * Define all necessary connection parameters for other classes here
 * 
 */

public class Properties {

	public static String expandProducts_url = "resources/v1/modeler/dseng/dseng:EngItem/%s/expand";

	public static String csrfEndPoint = "/resources/v1/application/CSRF";
	
	public static String endpointforDerivedOutput = "resources/v1/modeler/dsdo/dsdo:DerivedOutputs/Locate?$mask=dsmvdo:DerivedOutputsMask.AllDetails";
	
	public static String endpointforDerivedOutputDownload = "resources/v1/modeler/dsdo/dsdo:DerivedOutputs/%s/dsdo:DerivedOutputFiles/%s/DownloadTicket";

	public static String endPointforgettingPositions = "resources/v1/modeler/dseng/dseng:EngItem/%s/dseng:EngInstance/%s?$mask=dsmveng:EngInstanceMask.Position&$fields=dsmveno:SupportedTypes,dsmvcfg:attribute.hasConfiguredInstance";
	
	public static String getDerivedOutputRulesData ="resources/v1/modeler/dsdo/dsdo:DerivedOutputRules";
	
	public static String createDerivedOutputRulesData ="resources/v1/modeler/dsdo/dsdo:DerivedOutputJobs";
}
