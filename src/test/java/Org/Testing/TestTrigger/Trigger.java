package Org.Testing.TestTrigger;

import java.io.IOException;

import org.testng.annotations.Test;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeSuite;

import Org.Testing.TestCases.TC1;
import Org.Testing.TestCases.TC2;
import Org.Testing.TestCases.TC3;
import Org.Testing.TestCases.TC4;
import Org.Testing.Support.LegacyApiFixture;
import io.restassured.RestAssured;
import io.restassured.config.ObjectMapperConfig;
import io.restassured.mapper.ObjectMapperType;

public class Trigger {

		private static final LegacyApiFixture API_FIXTURE = new LegacyApiFixture();

		@BeforeSuite(alwaysRun = true)
		public void startLocalApi() throws IOException {
			API_FIXTURE.start();
			System.setProperty("api.base.url", API_FIXTURE.baseUrl());
			// Cucumber's report formatter uses Jackson 2 while Rest Assured 7 also supports Jackson 3.
			// Gson keeps request/response object mapping independent from that report dependency.
			RestAssured.config = RestAssured.config().objectMapperConfig(
					ObjectMapperConfig.objectMapperConfig().defaultObjectMapperType(ObjectMapperType.GSON));
		}

		@AfterSuite(alwaysRun = true)
		public void stopLocalApi() {
			API_FIXTURE.close();
			System.clearProperty("api.base.url");
			RestAssured.reset();
		}
	
		@Test(priority=1)
		public void second() throws IOException
		{
			System.out.println("Called Test Case 2- post() Request");
			TC2 TC2Obj=new TC2();
			TC2Obj.testcase2();
			System.out.println("--------------End of Test Case 2 the post() Request-------------");
			System.out.println("\n");
		}
		
		//We have set the priority of TC1 as 2 with @Test annotation to this test case
		@Test(priority=2)
		public void first() throws IOException
		{
			System.out.println("Called Test Case 1- get() Request");
			TC1 TC1Obj=new TC1();
			TC1Obj.testcase1();
			System.out.println("--------------End of Test Case 1 the get() Request--------------");
			System.out.println("\n");
		}
		
		//We have set the priority of TC4 as 3 with @Test annotation to this test case
		@Test(priority=3)
		public void fourth() throws IOException
		{
			System.out.println("Called Test Case 4- put() Request");
			TC4 TC4Obj=new TC4();
			TC4Obj.testcase4();
			System.out.println("--------------End of Test Case 4 the put() Request--------------");
			System.out.println("\n");
		}
		
		//We have set the priority of TC3 as 4 with @Test annotation to this test case
		@Test(priority=4)
		public void third() throws IOException
		{
			System.out.println("Called Test Case 3- delete() Request");
			TC3 TC3Obj=new TC3();
			TC3Obj.testcase3();
			System.out.println("-------------End of Test Case 3 the delete() Request------------");
		}

}
