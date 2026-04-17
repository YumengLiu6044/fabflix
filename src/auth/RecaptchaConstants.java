package auth;

public enum RecaptchaConstants {
	VERIFY_URL("https://www.google.com/recaptcha/api/siteverify"),
	SECRET_KEY("6LfiiF8sAAAAAFpxvl1Bgnhtr80iJtyFDgKEDRGv");

	private final String value;

	RecaptchaConstants(String value) {
		this.value = value;
	}

	public String get() {
		return value;
	}
}
