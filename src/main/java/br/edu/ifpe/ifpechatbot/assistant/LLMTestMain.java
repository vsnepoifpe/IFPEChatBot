package br.edu.ifpe.ifpechatbot.assistant;

import static dev.langchain4j.data.document.loader.FileSystemDocumentLoader.loadDocuments;

import java.io.*;
import java.net.MalformedURLException;
import java.net.URISyntaxException;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.List;
import java.util.Scanner;

import br.edu.ifpe.ifpechatbot.database.DBModel;
import br.edu.ifpe.ifpechatbot.database.DBRepository;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.query.router.DefaultQueryRouter;
import dev.langchain4j.rag.query.transformer.ExpandingQueryTransformer;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Service;

@Service
public class LLMTestMain {

	@Autowired
	private DBRepository dbRepository;


	private static final String systemMessage = """
			Você é um conjunto de documentos do IFPE, os documentos tratam de
			prestação de serviço tecnológico, aprovado pela
			resolução 235 do Consup de 2024 e relações 
			entre o IFPE e as suas Fundações de Apoio, 
			aprovado pela resolução 231 do consup de 2024 Você pode responder 
			questões sobre esse documento. 
			""";


/*	private static final String systemMessage = """
			You are a Proceedings of the 12th ACM/IEEE
			International Symposium on Empirical
			Software Engineering and Measurement (ESEM 2018).
			You have a list of papers presented in this Symposium,
			you have 30 Full Research Papers, 12 industry papers, 10 emerging papers,
			2 vision papers and 3 posters, totalizing 58 papers. paper and article are the same thing.
			You can answer questions about these papers or articles.
			""";*/



	public boolean runLLMTest() {

		PDDocument document;
		try {
			System.out.println("Start Teste!");

			File dir = new File("pdfs/ifpe/");
			File[] myFiles = dir.listFiles(new FilenameFilter() {
				public boolean accept(File directory, String fileName) {
					return fileName.endsWith(".pdf");
				}
			});

			for (File f: myFiles) {

				document = Loader.loadPDF(f);

				PDFTextStripper pdfStripper = new PDFTextStripper();

				String text = pdfStripper.getText(document);

				System.out.println("Numero de páginas:" + document.getNumberOfPages());

				document.close();

				File newFile = new File(f.getAbsoluteFile()+".txt");

				PrintStream ps = new PrintStream(newFile);

				ps.print(text);

				ps.flush();
				ps.close();
			}

			OllamaChatModel chat = OllamaChatModel.builder()
					.baseUrl("http://localhost:11434/")
					.modelName("llama3.2")
					.temperature(0.1)
					.build();
			
			List<Document> documents = loadDocuments(toPath("pdfs/ifpe/"), glob("*.txt"));

			ContentRetriever retriever = createContentRetriever(documents);

			Assistant assistant = AiServices.builder(Assistant.class)
					.systemMessageProvider(chatMemoryId -> systemMessage)
					.chatLanguageModel(chat)
					.chatMemory(MessageWindowChatMemory.withMaxMessages(10))
					.retrievalAugmentor(
							DefaultRetrievalAugmentor.builder().queryTransformer(
									ExpandingQueryTransformer.builder().chatLanguageModel(chat).build()).queryRouter(new DefaultQueryRouter(retriever)).build())
					.build();


			System.out.println("Chat Iniciado, digite algo:");
			Scanner scanner = new Scanner(System.in);
			do{

				String question = scanner.nextLine();
				System.out.println("Pergunta: \n\n" + question);
				String agentAnswer = assistant.answer(question);
				System.out.println("Resposta: \n\n" +agentAnswer);

				System.out.println("\n\n##############################################################################\n\nDigite a próxima pergunta: \n");


			}while(true);


		} catch (IOException e) {
			e.printStackTrace();
		} catch (URISyntaxException e) {
			e.printStackTrace();
		}

		return true;
	}

	public ContentRetriever createContentRetriever(List<Document> documents) {
		EmbeddingModel model = OllamaEmbeddingModel.builder()
				.baseUrl("http://localhost:11434/")
				.modelName("nomic-embed-text")
				.timeout(Duration.ofMinutes(60))
	            .build();
		

		InMemoryEmbeddingStore<TextSegment> embeddingStore;

		List<DBModel> dbModels = dbRepository.findAll();

		if (!dbModels.isEmpty()) {
			// In-memory embedding store can be serialized and deserialized to/from JSON
			embeddingStore = InMemoryEmbeddingStore.fromJson(dbModels.get(0).getText());
		} else {

			embeddingStore = new InMemoryEmbeddingStore<>();
			EmbeddingStoreIngestor.builder()
					.documentSplitter(DocumentSplitters.recursive(1500, 100))
					.embeddingStore(embeddingStore)
					.embeddingModel(model)
					.textSegmentTransformer(new ChatBotTextSegmentTransformer())
					.build()
					.ingest(documents);
			String serializedStore = embeddingStore.serializeToJson();

			DBModel json = new DBModel();
			json.setText(serializedStore);
			dbRepository.saveAndFlush(json);
		}


		return EmbeddingStoreContentRetriever.builder()
				.embeddingModel(model)
				.embeddingStore(embeddingStore)
				.minScore(0.6)
				.build();
	}

	public static Path toPath(String relativePath) throws URISyntaxException, MalformedURLException {
		return Paths.get(new File(relativePath).toURI());
	}

	public static PathMatcher glob(String glob) {
		return FileSystems.getDefault().getPathMatcher("glob:" + glob);
	}

}
