package comtax.gov.webapp.exception;

public class UnauthorizedReleaseException extends RuntimeException {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private final String officeId;
	private final String postingId;

	public UnauthorizedReleaseException(String officeId, String postingId) {
		super("Unauthorized: You are not authorized to release this posting for Office ID: " + officeId);
		this.officeId = officeId;
		this.postingId = postingId;
	}

	public String getOfficeId() {
		return officeId;
	}

	public String getPostingId() {
		return postingId;
	}
}