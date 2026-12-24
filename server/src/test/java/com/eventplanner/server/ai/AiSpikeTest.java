package com.eventplanner.server.ai;

/**
 * T-AI - technology spike. Run as Java Application while Ollama is running.
 * Test 1: the model answers a simple question.
 * Test 2: the model chooses ONLY from vendors we give it (this is how the AI agent - PB-19 - will work).
 */
public class AiSpikeTest {

    public static void main(String[] args) throws Exception {
        OllamaClient ai = new OllamaClient("http://localhost:11434", "qwen2.5:3b");

        // ---- Test 1: simple question ----
        System.out.println("=== Test 1: simple question ===");
        long t0 = System.currentTimeMillis();
        String a1 = ai.ask("In one short sentence: what is important when choosing a DJ for a wedding?");
        System.out.println(a1);
        System.out.println("(took " + (System.currentTimeMillis() - t0) / 1000.0 + " s)\n");

        // ---- Test 2: answer only from our data ----
        // In the real system this list comes from VendorRepository (approved vendors only).
        String vendors =
                "id=10, name=DJ Alon, type=DJ, city=Haifa, rating=4.8, price=4000\n"
              + "id=11, name=DJ Roy, type=DJ, city=Haifa, rating=4.2, price=3000\n"
              + "id=20, name=Garden Hall, type=EVENT_HALL, city=Haifa, rating=4.6, capacity=250, price=30000\n"
              + "id=21, name=Sea View Hall, type=EVENT_HALL, city=Tel Aviv, rating=4.9, capacity=400, price=45000\n"
              + "id=22, name=Small Hall, type=EVENT_HALL, city=Haifa, rating=4.0, capacity=120, price=15000\n";

        String prompt =
                "You are a wedding planning assistant.\n"
              + "Choose ONLY from this list of vendors:\n" + vendors
              + "\nThe event: wedding, 200 guests, in Haifa, total budget 40000.\n"
              + "Pick one EVENT_HALL and one DJ that fit the city, the number of guests and the budget.\n"
              + "Answer ONLY in this format: HALL=<id>; DJ=<id>; REASON=<one short sentence>";

        long t1 = System.currentTimeMillis();
        String a2 = ai.ask(prompt);
        System.out.println("=== Test 2: choose from our vendors ===");
        System.out.println(a2);
        System.out.println("(took " + (System.currentTimeMillis() - t1) / 1000.0 + " s)");

        // expected: HALL=20 (Haifa, 250 seats), DJ=10 or 11, total within 40000
        boolean ok = a2.contains("HALL=20") && (a2.contains("DJ=10") || a2.contains("DJ=11"));
        System.out.println(ok ? "\nPASS - the model chose valid vendors from our list"
                              : "\nCHECK - read the answer: the model may not follow the format every time");
    }
}