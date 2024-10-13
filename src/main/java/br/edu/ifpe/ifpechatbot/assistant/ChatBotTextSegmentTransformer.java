package br.edu.ifpe.ifpechatbot.assistant;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.data.segment.TextSegmentTransformer;

public class ChatBotTextSegmentTransformer implements TextSegmentTransformer {

    private static final String resume = """
			You are a Proceedings from ESEM 2018 event.
			You have a list of articles presented in this event,
			you have 30 Full Research articles, 12 industry articles, 10 emerging articles,
			2 vision articles and 3 posters, totalizing 58 articles.
			You can answer questions about these articles.
			""";

    /**
     * Transforms a provided segment.
     *
     * @param segment The segment to be transformed.
     * @return The transformed segment, or null if the segment should be filtered out.
     */
    @Override
    public TextSegment transform(TextSegment segment) {


        String newText = segment.text();

        newText = resume + "  " + newText;


        return TextSegment.from(newText);
    }
}
