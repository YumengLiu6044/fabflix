package auth;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import javax.net.ssl.HttpsURLConnection;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.URL;

public class RecaptchaVerifyUtils {
	public static boolean verify(String gRecaptchaResponse) throws Exception {
		URL verifyUrl = new URL(RecaptchaConstants.VERIFY_URL.get());

		// Open Connection to URL
		HttpsURLConnection conn = (HttpsURLConnection) verifyUrl.openConnection();

		// Add Request Header
		conn.setRequestMethod("POST");
		conn.setRequestProperty("User-Agent", "Mozilla/5.0");
		conn.setRequestProperty("Accept-Language", "en-US,en;q=0.5");

		// Data will be sent to the server.
		String postParams = "secret=" + RecaptchaConstants.SECRET_KEY.get() + "&response=" + gRecaptchaResponse;

		// Send Request
		conn.setDoOutput(true);

		// Get the output stream of Connection
		// Write data in this stream, which means to send data to Server.
		OutputStream outStream = conn.getOutputStream();
		outStream.write(postParams.getBytes());

		outStream.flush();
		outStream.close();

		// Get the InputStream from Connection to read data sent from the server.
		InputStream inputStream = conn.getInputStream();
		InputStreamReader inputStreamReader = new InputStreamReader(inputStream);

		JsonObject jsonObject = new Gson().fromJson(inputStreamReader, JsonObject.class);

		inputStreamReader.close();
		return jsonObject.get("success").getAsBoolean();
	}

}