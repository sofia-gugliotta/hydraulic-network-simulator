package hydraulic;

/**
 * Main class that acts as a container of the elements for
 * the simulation of a hydraulics system
 * 
 */
public class HSystem {

// R1
	/**
	 * Adds a new element to the system
	 * 
	 * @param elem the new element to be added to the system
	 */
	Element[] elements = new Element[100];
	int elementCount = 0;

	public void addElement(Element elem){
		elements[elementCount++] = elem;
	}

	/**
	 * returns the number of elements currently present in the system
	 * 
	 * @return count of elements
	 */
	public int size() {
        return elementCount;
    }

	/**
	 * returns the element added so far to the system
	 * 
	 * @return an array of elements whose length is equal to 
	 * 							the number of added elements
	 */
	public Element[] getElements(){
		Element[] systemElements = new Element[elementCount];
		for (int i = 0; i < elementCount; i++){
			systemElements[i] = elements[i];
		}
		return systemElements;
	}

// R2
	/**
	 * Starts the simulation of the system.
	 * The notifications about the simulations are sent
	 * to an observer object
	 * Before starting simulation, the parameters of the
	 * elements in the system must be defined
	 * 
	 * @param observer the observer receiving notifications
	 */
	public void simulate(SimulationObserver observer){

		for (Element element : getElements()) {
			if (element instanceof Source) {
				simulateElement(element, SimulationObserver.NO_FLOW, observer);
			}
		}

	}

	private void simulateElement(Element element, double inFlow, SimulationObserver observer) {

		String name = element.getName();

		if (element instanceof Source) {
			Source source = (Source) element;
			double outFlow = source.getFlow();

			observer.notifyFlow("Source", name, SimulationObserver.NO_FLOW, outFlow);

			simulateElement(source.getOutput(), outFlow, observer);

		} else if (element instanceof Tap) {
			Tap tap = (Tap) element;
			double outFlow;
			
			if (tap.isOpen()) {
				outFlow = inFlow;
			} else {
				outFlow = 0.0;
			}

			observer.notifyFlow("Tap", name, inFlow, outFlow);

			simulateElement(tap.getOutput(), outFlow, observer);

		} else if (element instanceof Split && !(element instanceof Multisplit)) {
			Split split = (Split) element;
			double outFlow = inFlow / 2.0;

			observer.notifyFlow("Split", name, inFlow, outFlow, outFlow);

			Element[] outputs = split.getOutputs();
			simulateElement(outputs[0], outFlow, observer);
			simulateElement(outputs[1], outFlow, observer);

		} else if (element instanceof Sink) {
			observer.notifyFlow("Sink", name, inFlow, SimulationObserver.NO_FLOW);
		
		} else if (element instanceof Multisplit) {
			Multisplit msplit = (Multisplit) element;
			Element[] outputs = msplit.getOutputs();
			double[] proportions = msplit.getProportions();
			double[] outFlows = new double[outputs.length];

			for (int i=0; i< outputs.length; i++) {
				outFlows[i] = inFlow * proportions[i];
			}

			observer.notifyFlow("Multisplit", name, inFlow, outFlows);

			for (int i = 0; i < outputs.length; i++) {
				if (outputs[i] != null) {
					simulateElement(outputs[i], outFlows[i], observer);
				}
			}

		}
}

// R4
	/**
	 * Deletes a previously added element 
	 * with the given name from the system
	 */
	public boolean deleteElement(String name) {

		int index = -1;

		for (int i = 0; i < elementCount; i++) {
			if (elements[i] != null && elements[i].getName().equals(name)) {
				index = i;
				break;
			}
		}
		
		if (index == -1) {
			return false;
		}

		Element toRemove = elements[index];
		Element downstream = null;

		if (toRemove instanceof Split) {
			int connected = 0;
			for (Element output : toRemove.getOutputs()) {
				if (output != null) {
					connected++;
					downstream = output;
				}
			}
			if (connected > 1) {
				return false;
			}
		
		} else {
			downstream = toRemove.getOutput();
		}
	
		for (int i = 0; i < elements.length; i++) {
			Element current = elements[i];
			if (current == null || current == toRemove) {
				continue;
			}
			if (current instanceof Split) {
				Element[] outputs = current.getOutputs();
				for (int j = 0; j < outputs.length; j++) {
					if (outputs[j] == toRemove) {
						current.connect(downstream, j);
					}
				}
			} else if (current.getOutput() == toRemove) {
				current.connect(downstream);
			}
		}
	
		for (int i = index; i < elementCount - 1; i++) {
			elements[i] = elements[i + 1];
		}
		
		elements[elementCount - 1] = null;
		elementCount--;
		
		return true;

	}

// R5
	/**
	 * Starts the simulation of the system; if {@code enableMaxFlowCheck} is {@code true},
	 * checks also the elements maximum flows against the input flow.
	 * If {@code enableMaxFlowCheck} is {@code false}  a normal simulation as
	 * the method {@link #simulate(SimulationObserver)} is performed.
	 * Before performing a checked simulation, the max flows of the elements in the
	 * system must be defined.
	 */
	public void simulate(SimulationObserver observer, boolean enableMaxFlowCheck) {
		for (Element element : elements) {
			if (element instanceof Source) {
				simulateElement(element, 0.0, observer, enableMaxFlowCheck);
			}
		}
	}

	private void simulateElement(Element element, double inFlow, SimulationObserver observer, boolean enableMaxFlowCheck) {

    	if (element == null) {
        	return;
    	}

    	String name = element.getName();

    	if (enableMaxFlowCheck && !(element instanceof Source) && inFlow > element.getMaxFlow()) {
        	observer.notifyFlowError(element.getClass().getSimpleName(), name, inFlow, element.getMaxFlow());
    	}

    	if (element instanceof Source) {
        	Source source = (Source) element;
        	double outFlow = source.getFlow();

        	observer.notifyFlow("Source", name, SimulationObserver.NO_FLOW, outFlow);
        	simulateElement(source.getOutput(), outFlow, observer, enableMaxFlowCheck);

    	} else if (element instanceof Tap) {
        	Tap tap = (Tap) element;
        	double outFlow = tap.isOpen() ? inFlow : 0.0;

        	observer.notifyFlow("Tap", name, inFlow, outFlow);
        	simulateElement(tap.getOutput(), outFlow, observer, enableMaxFlowCheck);

    	} else if (element instanceof Multisplit) {
        // Check Multisplit before Split because it extends Split.
        	Multisplit multi = (Multisplit) element;
        	Element[] outputs = multi.getOutputs();
        	double[] proportions = multi.getProportions();
        	double[] outFlows = new double[outputs.length];

        	for (int i = 0; i < outputs.length; i++) {
            	outFlows[i] = inFlow * proportions[i];
        	}

        	observer.notifyFlow("Multisplit", name, inFlow, outFlows);

        	for (int i = 0; i < outputs.length; i++) {
            	simulateElement(outputs[i], outFlows[i], observer, enableMaxFlowCheck);
        	}

    	} else if (element instanceof Split) {
        	Split split = (Split) element;
        	Element[] outputs = split.getOutputs();
        	double outFlow = inFlow / 2.0;

        	observer.notifyFlow("Split", name, inFlow, outFlow, outFlow);

        	for (Element output : outputs) {
            	simulateElement(output, outFlow, observer, enableMaxFlowCheck);
        	}

		} else if (element instanceof Sink) {
        observer.notifyFlow("Sink", name, inFlow,SimulationObserver.NO_FLOW);
    	}
	
	}

}
