package Org.Testing.TestSteps;

import java.util.Properties;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import static io.restassured.RestAssured.given;


import Org.Testing.Payloads.PojoBodyData;


public class HttpMethods {

	private final Properties properties;
	
	public HttpMethods(Properties Pr)
	{
		this.properties=Pr;
	}
	
	public Response GetRequest(String id, String URI)
	{
		Response Res=
				given()
				.contentType(ContentType.JSON)
				.when()
		.get(properties.getProperty(URI));
		
		return Res;
	}

	public Response PostRequest(PojoBodyData Body, String URI)
	{
		Response Res=
				given()
				.contentType(ContentType.JSON)
				.body(Body)
				.when()
		.post(properties.getProperty(URI));
		
		return Res;
	}
	
	public Response DeleteData(String id, String URI)
	{
		String FinalUri = properties.getProperty(URI)+"/"+id;
		
		Response Res=
				given()
				.contentType(ContentType.JSON)
				.when()
				.delete(FinalUri);
		
		return Res;
	}
	
	public Response PutRequest(PojoBodyData Body, String URI, String id)
	{
		
		String FinalUri = properties.getProperty(URI)+"/"+id;
		
		Response Res=
				given()
				.contentType(ContentType.JSON)
				.body(Body)
				.when()
				.put(FinalUri);
		
		return Res;
	}

}
