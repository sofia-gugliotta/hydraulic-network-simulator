package hydraulic;

/**
 * Represents a split element, a.k.a. T element
 * 
 * During the simulation each downstream element will
 * receive a stream that is half the input stream of the split.
 */

public class Split extends Element {

	/**
	 * Constructor
	 * @param name name of the split element
	 */

	private Element[] outputFlows = new Element[2];

	public Split(String name) {
		super(name);
	}
	
	@Override 
	public void connect(Element elem, int index) {
		outputFlows[index] = elem;
	}

	@Override 
	public Element[] getOutputs() {
		return outputFlows;
	}

	
}
