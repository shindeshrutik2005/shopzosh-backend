package com.zosh.service.Impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zosh.exception.ProductException;
import com.zosh.model.Category;
import com.zosh.model.Product;
import com.zosh.repository.CartItemRepository;
import com.zosh.repository.CategoryRepository;
import com.zosh.repository.ProductsRepository;
import com.zosh.request.CreateProductRequest;
import com.zosh.request.UpdateProductRequest;
import com.zosh.service.ProductService;

@Service
public class ProductServiceImplementation implements ProductService {

	private static final Map<String, List<String>> MEN_CATEGORY_ALIASES = Map.ofEntries(
			Map.entry("mens_shirt", List.of("mens_shirts", "mens_shirt", "shirt")),
			Map.entry("mens_shirts", List.of("mens_shirts", "mens_shirt", "shirt")),
			Map.entry("shirt", List.of("mens_shirts", "mens_shirt", "shirt")),
			Map.entry("mens_jeans", List.of("mens_jeans", "men_jeans")),
			Map.entry("men_jeans", List.of("mens_jeans", "men_jeans")),
			Map.entry("jackets", List.of("mens_jackets", "jackets")),
			Map.entry("mens_jackets", List.of("mens_jackets", "jackets")),
			Map.entry("sweaters", List.of("mens_sweaters", "mens_sweatshirts", "sweaters", "sweatshirts")),
			Map.entry("mens_sweaters", List.of("mens_sweaters", "mens_sweatshirts", "sweaters", "sweatshirts")),
		Map.entry("t_shirts", List.of("mens_t_shirts", "mens_tshirts", "t_shirts", "tshirts", "mens_shirts")),
		Map.entry("mens_t_shirts", List.of("mens_t_shirts", "mens_tshirts", "t_shirts", "tshirts", "mens_shirts")),
			Map.entry("activewear", List.of("mens_activewear", "activewear")),
			Map.entry("mens_activewear", List.of("mens_activewear", "activewear"))
	);

	private static final Map<String, List<String>> WOMEN_CATEGORY_ALIASES = Map.ofEntries(
			Map.entry("gowns", List.of("gowns", "gouns")),
			Map.entry("gouns", List.of("gowns", "gouns")),
			Map.entry("dresses", List.of("dresses", "womens_dress", "dress")),
			Map.entry("womens_dress", List.of("dresses", "womens_dress", "dress")),
			Map.entry("womens_jeans", List.of("womens_jeans", "women_jeans")),
			Map.entry("women_jeans", List.of("womens_jeans", "women_jeans")),
			Map.entry("tops", List.of("tops", "top")),
			Map.entry("top", List.of("tops", "top")),
			Map.entry("lehenga_choli", List.of("lehenga_choli", "lengha_choli", "lenhga_choli")),
			Map.entry("lengha_choli", List.of("lehenga_choli", "lengha_choli", "lenhga_choli")),
			Map.entry("lenhga_choli", List.of("lehenga_choli", "lengha_choli", "lenhga_choli")),
			Map.entry("jackets", List.of("womens_jackets", "jackets")),
			Map.entry("womens_jackets", List.of("womens_jackets", "jackets")),
			Map.entry("sarees", List.of("womens_sarees", "sarees", "saree")),
			Map.entry("womens_sarees", List.of("womens_sarees", "sarees", "saree")),
			Map.entry("kurtas", List.of("womens_kurtas", "kurtas", "womens_kurta_set")),
			Map.entry("womens_kurtas", List.of("womens_kurtas", "kurtas", "womens_kurta_set")),
			Map.entry("womens_sweatshirts", List.of("womens_sweatshirts", "womens_sweaters", "sweatshirts", "sweaters")),
			Map.entry("sweatshirts", List.of("womens_sweatshirts", "womens_sweaters", "sweatshirts", "sweaters")),
			Map.entry("sweaters", List.of("womens_sweaters", "womens_sweatshirts", "sweaters", "sweatshirts")),
			Map.entry("womens_sweaters", List.of("womens_sweaters", "womens_sweatshirts", "sweaters", "sweatshirts")),
			Map.entry("t_shirts", List.of("womens_t_shirts", "womens_tshirts", "t_shirts", "tshirts")),
			Map.entry("womens_t_shirts", List.of("womens_t_shirts", "womens_tshirts", "t_shirts", "tshirts"))
	);

	private static final Set<String> GENDER_TERMS_MEN = Set.of("men", "mens", "man", "male", "gentlemen", "guy", "guys", "boy", "boys");
	private static final Set<String> GENDER_TERMS_WOMEN = Set.of("women", "womens", "woman", "female", "ladies", "lady", "girl", "girls");

	private static final Set<String> COMMON_COLORS = Set.of(
			"black", "white", "red", "blue", "green", "pink", "yellow", "brown", "beige", "grey", "gray",
			"maroon", "purple", "orange", "navy", "navy blue", "cream", "gold", "silver", "lavender",
			"peach", "teal", "wine", "olive", "multicolor", "khaki", "tan", "coral", "magenta",
			"turquoise", "indigo", "violet", "bronze", "copper", "platinum", "charcoal", "off white", "off-white"
	);

	private static final Set<String> GENERIC_WORDS = Set.of(
			"the", "a", "an", "for", "with", "and", "or", "in", "on", "at", "to",
			"of", "my", "your", "his", "her", "its", "our", "their",
			"buy", "shop", "online", "store", "best", "top", "new", "latest",
			"size", "sizes", "price", "cheap", "expensive", "sale", "discount", "offer"
	);

	@Autowired
	private ProductsRepository productsRepository;

	@Autowired
	private CategoryRepository categoryRepository;
	
	@Autowired
	private CartItemRepository cartItemRepository;

	@Override
	public Product createProduct(CreateProductRequest req) {

		String topName = normalizeCategoryName(req.getTopLavelCategory());
		String secondName = normalizeCategoryName(req.getSecondLavelCategory());
		String thirdName = normalizeCategoryName(req.getThirdLavelCategory());

		Category topLevel = categoryRepository.findFirstByNameIgnoreCaseAndParentCategoryIsNull(topName);

		if (topLevel == null) {
			Category newTopLevel = new Category();
			newTopLevel.setName(topName);
			newTopLevel.setParentCategory(null);
			newTopLevel.setLevel(1);
			topLevel = categoryRepository.save(newTopLevel);
		}

		Category secondLevel = categoryRepository.findFirstByNameIgnoreCaseAndParentCategoryId(secondName, topLevel.getId());

		if (secondLevel == null) {
			Category newSecondLevel = new Category();
			newSecondLevel.setName(secondName);
			newSecondLevel.setParentCategory(topLevel);
			newSecondLevel.setLevel(2);
			secondLevel = categoryRepository.save(newSecondLevel);
		}

		Category thirdLevel = categoryRepository.findFirstByNameIgnoreCaseAndParentCategoryId(thirdName, secondLevel.getId());

		if (thirdLevel == null) {
			Category newThirdLevel = new Category();
			newThirdLevel.setName(thirdName);
			newThirdLevel.setParentCategory(secondLevel);
			newThirdLevel.setLevel(3);
			thirdLevel = categoryRepository.save(newThirdLevel);
		}

		Product product = new Product();
		product.setTitle(req.getTitle());
		product.setColor(req.getColor());
		product.setDescription(req.getDescription());
		product.setDiscountedPrice(req.getDiscountedPrice());
		Integer discountPercent = req.getDiscountPersent();
		if (discountPercent == null && req.getPrice() != null && req.getPrice() > 0 && req.getDiscountedPrice() != null) {
			discountPercent = (int) Math.round(((req.getPrice() - req.getDiscountedPrice()) * 100.0) / req.getPrice());
		}
		product.setDiscountPersent(discountPercent);
		product.setImageUrl(req.getImageUrl());
		product.setBrand(req.getBrand());
		product.setPrice(req.getPrice());
		product.setSize(req.getSize());
		product.setQuantity(req.getQuantity());
		product.setNumRatings(0);
		product.setCategory(thirdLevel);
		product.setCreatedAt(LocalDateTime.now());

		return productsRepository.save(product);
	}

	@Override
	public String deleteProduct(Long productId) throws ProductException {
		Product product = findProductById(productId);
		product.getSize().clear();
		productsRepository.delete(product);
		return "Product deleted successfully";
	}

	@Override
	public Product updateProduct(Long productId, UpdateProductRequest req) throws ProductException {
		Product product = findProductById(productId);

		if (req.getTitle() != null) {
			product.setTitle(req.getTitle());
		}

		if (req.getDescription() != null) {
			product.setDescription(req.getDescription());
		}

		if (req.getPrice() != null) {
			product.setPrice(req.getPrice());
		}

		if (req.getDiscountedPrice() != null) {
			product.setDiscountedPrice(req.getDiscountedPrice());
		}

		if (req.getDiscountPersent() != null) {
			product.setDiscountPersent(req.getDiscountPersent());
		}

		if (req.getQuantity() != null) {
			product.setQuantity(req.getQuantity());
		}

		if (req.getImageUrl() != null) {
			product.setImageUrl(req.getImageUrl());
		}

		if (req.getBrand() != null) {
			product.setBrand(req.getBrand());
		}

		if (req.getColor() != null) {
			product.setColor(req.getColor());
		}

		if (req.getSize() != null) {
			product.setSize(req.getSize());
		}

		// Handle category update using category name strings (same as createProduct)
		if (req.getTopLavelCategory() != null && req.getSecondLavelCategory() != null && req.getThirdLavelCategory() != null) {
			String topName = normalizeCategoryName(req.getTopLavelCategory());
			String secondName = normalizeCategoryName(req.getSecondLavelCategory());
			String thirdName = normalizeCategoryName(req.getThirdLavelCategory());

			Category topLevel = categoryRepository.findFirstByNameIgnoreCaseAndParentCategoryIsNull(topName);

			if (topLevel == null) {
				Category newTopLevel = new Category();
				newTopLevel.setName(topName);
				newTopLevel.setParentCategory(null);
				newTopLevel.setLevel(1);
				topLevel = categoryRepository.save(newTopLevel);
			}

			Category secondLevel = categoryRepository.findFirstByNameIgnoreCaseAndParentCategoryId(secondName, topLevel.getId());

			if (secondLevel == null) {
				Category newSecondLevel = new Category();
				newSecondLevel.setName(secondName);
				newSecondLevel.setParentCategory(topLevel);
				newSecondLevel.setLevel(2);
				secondLevel = categoryRepository.save(newSecondLevel);
			}

			Category thirdLevel = categoryRepository.findFirstByNameIgnoreCaseAndParentCategoryId(thirdName, secondLevel.getId());

			if (thirdLevel == null) {
				Category newThirdLevel = new Category();
				newThirdLevel.setName(thirdName);
				newThirdLevel.setParentCategory(secondLevel);
				newThirdLevel.setLevel(3);
				thirdLevel = categoryRepository.save(newThirdLevel);
			}

			product.setCategory(thirdLevel);
		}

		return productsRepository.save(product);
	}

	public List<Product> findAllProducts() {
		return productsRepository.findAll();
	}

	@Override
	public Product findProductById(Long productId) throws ProductException {
		Optional<Product> opt = productsRepository.findById(productId);

		if (opt.isPresent()) {
			return opt.get();
		}

		throw new ProductException("Product not found with id " + productId);
	}

	@Override
	public List<Product> findProductByCategory(String category) {
		List<String> aliases = resolveCategoryAliases(category, null);
		if (aliases.isEmpty()) {
			return List.of();
		}

		return productsRepository.findAll().stream()
				.filter(product -> product.getCategory() != null && product.getCategory().getName() != null
						&& aliases.contains(normalizeCategoryName(product.getCategory().getName())))
				.collect(Collectors.toList());
	}

	@Override
	public Page<Product> getAllProduct(String category, List<String> colors, List<String> sizes, Integer minPrice,
			Integer maxPrice, Integer minDiscount, String sort, String stock, Integer pageNumber, Integer pageSize) {
		return getAllProduct(category, null, colors, sizes, minPrice, maxPrice, minDiscount, sort, stock, pageNumber,
				pageSize);
	}

	@Override
	public Page<Product> getAllProduct(String category, String topCategory, List<String> colors, List<String> sizes,
			Integer minPrice, Integer maxPrice, Integer minDiscount, String sort, String stock, Integer pageNumber,
			Integer pageSize) {

		int page = pageNumber == null || pageNumber < 0 ? 0 : pageNumber;

		int size = pageSize == null || pageSize <= 0 ? 10 : pageSize;

		Pageable pageable = PageRequest.of(page, size);

		String normalizedTopCategory = normalizeCategoryName(topCategory);
		List<String> categoryAliases = resolveCategoryAliases(category, normalizedTopCategory);
		boolean hasCategories = !categoryAliases.isEmpty();
		List<String> queryCategories = hasCategories ? categoryAliases : List.of("");

		List<Product> products = productsRepository.filterProductsWithHierarchy(
				hasCategories,
				queryCategories,
				normalizedTopCategory,
				minPrice,
				maxPrice,
				minDiscount,
				sort);

		if (colors != null && !colors.isEmpty()) {
			products = products.stream().filter(
					p -> p.getColor() != null && colors.stream().anyMatch(c -> c.equalsIgnoreCase(p.getColor())))
					.collect(Collectors.toList());
		}

		if (sizes != null && !sizes.isEmpty()) {
			products = products.stream()
					.filter(p -> p.getSize() != null && p.getSize().stream()
							.anyMatch(s -> s.getName() != null && s.getQuantity() > 0
									&& sizes.stream().anyMatch(reqSize -> reqSize.equalsIgnoreCase(s.getName()))))
					.collect(Collectors.toList());
		}

		if ("in_stock".equalsIgnoreCase(stock)) {
			products = products.stream().filter(this::hasAvailableStock).collect(Collectors.toList());

		} else if ("out_of_stock".equalsIgnoreCase(stock)) {
			products = products.stream().filter(p -> !hasAvailableStock(p)).collect(Collectors.toList());
		}

		int startIndex = (int) pageable.getOffset();

		if (startIndex >= products.size()) {
			return new PageImpl<>(List.of(), pageable, products.size());
		}

		int endIndex = Math.min(startIndex + pageable.getPageSize(), products.size());

		List<Product> pageContent = products.subList(startIndex, endIndex);

		return new PageImpl<>(pageContent, pageable, products.size());
	}

	@Override
	public List<String> getSearchSuggestions(String query) {
		if (query == null || query.trim().isEmpty()) {
			return List.of();
		}
		String trimmedQuery = query.trim();
		List<String> titles = productsRepository.findProductTitlesByQuery(trimmedQuery);
		List<String> brands = productsRepository.findBrandsByQuery(trimmedQuery);
		List<String> categories = productsRepository.findCategoriesByQuery(trimmedQuery);
		
		return Stream.of(titles, brands, categories)
				.flatMap(List::stream)
				.distinct()
				.limit(10)
				.collect(Collectors.toList());
	}

	@Override
	public Page<Product> searchProducts(String query, String sort, Integer pageNumber, Integer pageSize) {
		int page = pageNumber == null || pageNumber < 0 ? 0 : pageNumber;
		int size = pageSize == null || pageSize <= 0 ? 20 : pageSize;
		Pageable pageable = PageRequest.of(page, size);

		String normalizedSort = sort != null ? sort : "";

		// Parse query into structured criteria
		SearchCriteria criteria = parseSearchQuery(query);

		// Build keywords string for title/description/brand search
		String keywords = criteria.keywords.isEmpty() ? "" : String.join(" ", criteria.keywords);

		// Fetch products matching all criteria (AND logic)
		List<Product> products = productsRepository.searchProductsByCriteria(
				criteria.gender,
				!criteria.categories.isEmpty(),
				criteria.categories.isEmpty() ? List.of() : new ArrayList<>(criteria.categories),
				!criteria.colors.isEmpty(),
				criteria.colors.isEmpty() ? List.of() : new ArrayList<>(criteria.colors),
				false,
				List.of(),
				keywords,
				normalizedSort
		);

		// Apply additional brand filtering if brands were identified
		if (!criteria.brands.isEmpty()) {
			products = products.stream()
					.filter(p -> p.getBrand() != null && criteria.brands.stream()
							.anyMatch(b -> p.getBrand().toLowerCase(Locale.ROOT).contains(b)))
					.collect(Collectors.toList());
		}

		// Apply scoring for ranking within matched products
		List<Product> rankedProducts = rankProducts(products, query, criteria);

		int startIndex = (int) pageable.getOffset();
		if (startIndex >= rankedProducts.size()) {
			return new PageImpl<>(List.of(), pageable, rankedProducts.size());
		}
		int endIndex = Math.min(startIndex + pageable.getPageSize(), rankedProducts.size());
		List<Product> pageContent = rankedProducts.subList(startIndex, endIndex);

		return new PageImpl<>(pageContent, pageable, rankedProducts.size());
	}

	private SearchCriteria parseSearchQuery(String query) {
		SearchCriteria criteria = new SearchCriteria();

		if (query == null || query.trim().isEmpty()) {
			return criteria;
		}

		String trimmedQuery = query.trim().toLowerCase(Locale.ROOT);
		String[] tokens = trimmedQuery.split("[\\s\\-_'\"\\.,;:!?()\\[\\]{}]+");

		Set<String> usedTokens = new HashSet<>();

		// 1. Identify gender terms
		for (String token : tokens) {
			String cleaned = cleanToken(token);
			if (cleaned.length() < 2) continue;
			
			if (GENDER_TERMS_MEN.contains(cleaned)) {
				criteria.gender = "men";
				usedTokens.add(token);
			} else if (GENDER_TERMS_WOMEN.contains(cleaned)) {
				criteria.gender = "women";
				usedTokens.add(token);
			}
		}

		// 2. Identify colors
		for (String token : tokens) {
			if (usedTokens.contains(token)) continue;
			String cleaned = cleanToken(token);
			if (COMMON_COLORS.contains(cleaned)) {
				criteria.colors.add(cleaned);
				usedTokens.add(token);
			}
		}

		// 3. Identify categories (check against known category names and aliases)
		Set<String> matchedCategories = new HashSet<>();
		for (String token : tokens) {
			if (usedTokens.contains(token)) continue;
			String cleaned = cleanToken(token);
			if (cleaned.length() < 2) continue;

			// Check against actual category names in database
			Category cat = categoryRepository.findByName(cleaned);
			if (cat != null) {
				matchedCategories.add(cat.getName());
				usedTokens.add(token);
				continue;
			}

			// Check aliases
			if (criteria.gender != null && "men".equals(criteria.gender)) {
				for (Map.Entry<String, List<String>> entry : MEN_CATEGORY_ALIASES.entrySet()) {
					if (entry.getValue().contains(cleaned)) {
						matchedCategories.addAll(entry.getValue());
						usedTokens.add(token);
						break;
					}
				}
			} else if (criteria.gender != null && "women".equals(criteria.gender)) {
				for (Map.Entry<String, List<String>> entry : WOMEN_CATEGORY_ALIASES.entrySet()) {
					if (entry.getValue().contains(cleaned)) {
						matchedCategories.addAll(entry.getValue());
						usedTokens.add(token);
						break;
					}
				}
			} else {
				// No gender specified, check both
				boolean found = false;
				for (Map.Entry<String, List<String>> entry : MEN_CATEGORY_ALIASES.entrySet()) {
					if (entry.getValue().contains(cleaned)) {
						matchedCategories.addAll(entry.getValue());
						found = true;
						break;
					}
				}
				if (!found) {
					for (Map.Entry<String, List<String>> entry : WOMEN_CATEGORY_ALIASES.entrySet()) {
						if (entry.getValue().contains(cleaned)) {
							matchedCategories.addAll(entry.getValue());
							found = true;
							break;
						}
					}
				}
				if (found) {
					usedTokens.add(token);
				}
			}
		}

		criteria.categories.addAll(matchedCategories);

		// 4. Remaining tokens as keywords (brand, title words, etc.)
		for (String token : tokens) {
			if (usedTokens.contains(token)) continue;
			String cleaned = cleanToken(token);
			if (cleaned.length() >= 2 && !GENERIC_WORDS.contains(cleaned)) {
				criteria.keywords.add(cleaned);
			}
		}

		// Also check for brand names in remaining tokens
		// We'll do brand matching during search

		return criteria;
	}

	private String cleanToken(String token) {
		String cleaned = token.toLowerCase(Locale.ROOT).trim();
		// Handle plural -> singular (basic)
		if (cleaned.endsWith("ies")) {
			cleaned = cleaned.substring(0, cleaned.length() - 3) + "y";
		} else if (cleaned.endsWith("es") && cleaned.length() > 3) {
			cleaned = cleaned.substring(0, cleaned.length() - 2);
		} else if (cleaned.endsWith("s") && cleaned.length() > 3) {
			cleaned = cleaned.substring(0, cleaned.length() - 1);
		}
		return cleaned;
	}

	private List<Product> rankProducts(List<Product> products, String query, SearchCriteria criteria) {
		if (products.isEmpty()) {
			return products;
		}

		String trimmedQuery = query != null ? query.trim().toLowerCase(Locale.ROOT) : "";
		Set<String> queryWords = new HashSet<>();
		if (!trimmedQuery.isEmpty()) {
			String[] tokens = trimmedQuery.split("[\\s\\-_'\"\\.,;:!?()\\[\\]{}]+");
			for (String token : tokens) {
				String cleaned = cleanToken(token);
				if (cleaned.length() >= 2) {
					queryWords.add(cleaned);
				}
			}
		}

		List<ScoredProduct> scoredProducts = new ArrayList<>();
		for (Product product : products) {
			int score = calculateScore(product, trimmedQuery, queryWords, criteria);
			if (score > 0) {
				scoredProducts.add(new ScoredProduct(product, score));
			}
		}

		scoredProducts.sort(Comparator.comparingInt((ScoredProduct sp) -> -sp.score)
				.thenComparing(sp -> sp.product.getDiscountedPrice() != null ? sp.product.getDiscountedPrice() : 0));

		return scoredProducts.stream().map(sp -> sp.product).collect(Collectors.toList());
	}

	private int calculateScore(Product product, String fullQuery, Set<String> queryWords, SearchCriteria criteria) {
		if (product == null) return 0;

		String title = product.getTitle() != null ? product.getTitle().toLowerCase(Locale.ROOT) : "";
		String brand = product.getBrand() != null ? product.getBrand().toLowerCase(Locale.ROOT) : "";
		String description = product.getDescription() != null ? product.getDescription().toLowerCase(Locale.ROOT) : "";
		String color = product.getColor() != null ? product.getColor().toLowerCase(Locale.ROOT) : "";

		String categoryName = "";
		String parentCategoryName = "";
		String grandParentCategoryName = "";
		if (product.getCategory() != null) {
			categoryName = product.getCategory().getName() != null ? product.getCategory().getName().toLowerCase(Locale.ROOT) : "";
			if (product.getCategory().getParentCategory() != null) {
				parentCategoryName = product.getCategory().getParentCategory().getName() != null
					? product.getCategory().getParentCategory().getName().toLowerCase(Locale.ROOT) : "";
				if (product.getCategory().getParentCategory().getParentCategory() != null) {
					grandParentCategoryName = product.getCategory().getParentCategory().getParentCategory().getName() != null
						? product.getCategory().getParentCategory().getParentCategory().getName().toLowerCase(Locale.ROOT) : "";
				}
			}
		}

		int score = 0;

		// 1. Exact title match (highest priority)
		if (!fullQuery.isEmpty() && (title.equals(fullQuery) || title.contains(fullQuery))) {
			score += 100;
		}

		// 2. Title contains all meaningful words
		int titleWordMatches = 0;
		for (String word : queryWords) {
			if (title.contains(word)) {
				titleWordMatches++;
			}
		}
		if (titleWordMatches == queryWords.size() && !queryWords.isEmpty()) {
			score += 80;
		} else if (titleWordMatches > 0) {
			score += 20 * titleWordMatches;
		}

		// 3. Brand exact match
		if (!fullQuery.isEmpty() && (brand.equals(fullQuery) || brand.contains(fullQuery))) {
			score += 60;
		}
		for (String word : queryWords) {
			if (brand.contains(word)) {
				score += 15;
			}
		}

		// 4. Category matches (high weight for exact category match)
		for (String word : queryWords) {
			if (categoryName.contains(word)) score += 30;
			if (parentCategoryName.contains(word)) score += 25;
			if (grandParentCategoryName.contains(word)) score += 20;
		}

		// 5. Color match (high weight when color is explicitly requested)
		if (!criteria.colors.isEmpty()) {
			for (String requestedColor : criteria.colors) {
				if (color.contains(requestedColor)) {
					score += 50;
				}
			}
		} else {
			for (String word : queryWords) {
				if (color.contains(word)) score += 10;
			}
		}

		// 6. Description match (lower priority)
		for (String word : queryWords) {
			if (description.contains(word)) score += 5;
		}

		// Hard filter: exclude products that don't match required criteria
		if (criteria.gender != null && !matchesGender(product, criteria.gender)) {
			return 0;
		}
		if (!criteria.categories.isEmpty() && !matchesAnyCategory(product, criteria.categories)) {
			return 0;
		}
		if (!criteria.colors.isEmpty() && !matchesAnyColor(product, criteria.colors)) {
			return 0;
		}

		return score;
	}

	private boolean matchesGender(Product product, String gender) {
		if (product.getCategory() == null) return false;
		Category cat = product.getCategory();
		while (cat != null) {
			if (gender.equalsIgnoreCase(cat.getName())) {
				return true;
			}
			cat = cat.getParentCategory();
		}
		return false;
	}

	private boolean matchesAnyCategory(Product product, Set<String> categories) {
		if (product.getCategory() == null) return false;
		String catName = product.getCategory().getName() != null ? product.getCategory().getName().toLowerCase(Locale.ROOT) : "";
		String parentName = "";
		String grandParentName = "";
		if (product.getCategory().getParentCategory() != null) {
			parentName = product.getCategory().getParentCategory().getName() != null 
				? product.getCategory().getParentCategory().getName().toLowerCase(Locale.ROOT) : "";
			if (product.getCategory().getParentCategory().getParentCategory() != null) {
				grandParentName = product.getCategory().getParentCategory().getParentCategory().getName() != null
					? product.getCategory().getParentCategory().getParentCategory().getName().toLowerCase(Locale.ROOT) : "";
			}
		}
		for (String c : categories) {
			if (catName.contains(c) || parentName.contains(c) || grandParentName.contains(c)) {
				return true;
			}
		}
		return false;
	}

	private boolean matchesAnyColor(Product product, Set<String> colors) {
		if (product.getColor() == null) return false;
		String color = product.getColor().toLowerCase(Locale.ROOT);
		for (String c : colors) {
			if (color.contains(c)) {
				return true;
			}
		}
		return false;
	}

	private static class SearchCriteria {
		String gender = null;
		Set<String> categories = new LinkedHashSet<>();
		Set<String> colors = new LinkedHashSet<>();
		Set<String> brands = new LinkedHashSet<>();
		Set<String> keywords = new LinkedHashSet<>();
	}

	private static class ScoredProduct {
		final Product product;
		final int score;
		
		ScoredProduct(Product product, int score) {
			this.product = product;
			this.score = score;
		}
	}

	private boolean hasAvailableStock(Product product) {
		if (product.getSize() != null && !product.getSize().isEmpty()) {
			return product.getSize().stream().anyMatch(s -> s.getQuantity() > 0);
		}
		return product.getQuantity() != null && product.getQuantity() > 0;
	}

	private String normalizeCategoryName(String value) {
		return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
	}

	private List<String> resolveCategoryAliases(String category, String topCategory) {
		String normalizedCategory = normalizeCategoryName(category);
		if (normalizedCategory.isEmpty()) {
			return List.of();
		}

		String normalizedTop = normalizeCategoryName(topCategory);
		if ("men".equals(normalizedTop)) {
			return MEN_CATEGORY_ALIASES.getOrDefault(normalizedCategory, List.of(normalizedCategory));
		}
		if ("women".equals(normalizedTop)) {
			return WOMEN_CATEGORY_ALIASES.getOrDefault(normalizedCategory, List.of(normalizedCategory));
		}

		if (normalizedCategory.startsWith("men")) {
			return MEN_CATEGORY_ALIASES.getOrDefault(normalizedCategory, List.of(normalizedCategory));
		}
		if (normalizedCategory.startsWith("women")
				|| List.of("gowns", "gouns", "dresses", "tops", "top", "lehenga_choli", "lengha_choli", "lenhga_choli",
						"sarees", "saree", "kurtas").contains(normalizedCategory)) {
			return WOMEN_CATEGORY_ALIASES.getOrDefault(normalizedCategory, List.of(normalizedCategory));
		}

		return List.of(normalizedCategory);
	}
}