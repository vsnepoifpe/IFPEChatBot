package br.edu.ifpe.ifpechatbot.assistant;

import static dev.langchain4j.data.document.loader.FileSystemDocumentLoader.loadDocuments;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.net.MalformedURLException;
import java.net.URISyntaxException;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.List;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.model.ollama.OllamaEmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;

public class LLMTestMain {

	/*
	private static final String systemMessage = """
			Você é um documento do IFPE, está relacionado a 
			prestação de serviço tecnológico, aprovado pela
			resolução 235 do Consup. Você pode responder 
			questões sobre esse documento. 
			""";
	*/
	private static final String systemMessage = """
			You are a Proceedings of the 12th ACM/IEEE
			International Symposium on Empirical
			Software Engineering and Measurement (ESEM 2018).
			You have a list of papers presented in this Symposium,
			you can answer questions about these papers.
			""";

	public static void main(String[] args) {

		PDDocument document;
		try {
			System.out.println("Start Teste!");
			File f = new File("pdfs/ESEM2018_proceedings.pdf");
			document = Loader.loadPDF(f);

			PDFTextStripper pdfStripper = new PDFTextStripper();

			String text = pdfStripper.getText(document);

			System.out.println("Numero de páginas:" + document.getNumberOfPages());

			document.close();
			
			File newFile = new File("pdfs/ESEM2018_proceedings.txt");
			
			PrintStream ps = new PrintStream(newFile);
			
			ps.print(text);
			
			ps.flush();
			ps.close();

			OllamaChatModel chat = OllamaChatModel.builder()
					.baseUrl("http://localhost:11434/")
					.modelName("llama3.2")
					.temperature(0.8)
					.build();

			//String agentAnswer = chat.generate("O que é o IFPE?");
			//System.out.println(agentAnswer);
			
			
			List<Document> documents = loadDocuments(toPath("pdfs"), glob("*.txt"));
			Assistant assistant = AiServices.builder(Assistant.class)
					.systemMessageProvider(chatMemoryId -> systemMessage)
					.chatLanguageModel(chat)
					.chatMemory(MessageWindowChatMemory.withMaxMessages(10))
					.contentRetriever(createContentRetriever(documents))
					.build();

			//agentAnswer = assistant.answer("Quais são as atividades de Prestação de Serviço?");
			//System.out.println(agentAnswer);
			
			//agentAnswer = assistant.answer("Como funciona o atendimento a entidades privadas?");
			//System.out.println(agentAnswer);
			
			System.out.println("How many papers are experiments?");
			String agentAnswer = assistant.answer("How many papers are experiments?");
			System.out.println(agentAnswer);
			
			System.out.println("Which papers are experiments?");
			agentAnswer = assistant.answer("Which papers are experiments?");
			System.out.println(agentAnswer);

		} catch (IOException e) {
			e.printStackTrace();
		} catch (URISyntaxException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	static ContentRetriever createContentRetriever(List<Document> documents) {
		EmbeddingModel model = OllamaEmbeddingModel.builder()
				.baseUrl("http://localhost:11434/")
				.modelName("nomic-embed-text")
				.timeout(Duration.ofMinutes(60))
	            .build();
		
		InMemoryEmbeddingStore<TextSegment> embeddingStore 
		= new InMemoryEmbeddingStore<>();
		
		EmbeddingStoreIngestor.builder()
        .documentSplitter(DocumentSplitters.recursive(1000,100))
        .embeddingStore(embeddingStore)
        .embeddingModel(model)
        .build()
        .ingest(documents);		
		
		return EmbeddingStoreContentRetriever.builder()
				.embeddingModel(model)
				.embeddingStore(embeddingStore)
				.build();
	}

	public static Path toPath(String relativePath) throws URISyntaxException, MalformedURLException {
		return Paths.get(new File(relativePath).toURI());
	}

	public static PathMatcher glob(String glob) {
		return FileSystems.getDefault().getPathMatcher("glob:" + glob);
	}

}
