import {insertHeader, escapeHTML} from './utils.js';

$(document).ready(function () {
	// Setup header
	insertHeader();

	// Refs
	const refs = {
		moviesList: $("#movies-list"),
		sortBySelect: $("#sort-by-select"),
		pageSizeSelect: $("#page-size-select"),
		pageNumberTag: $("#page-number-tag"),
		clearAllButton: $("#clear-all-button"),
		filtersSection: $("#filters-section"),

		// pagination
		firstPageBtn: $("#first-page-button"),
		prevPageBtn: $("#prev-page-button"),
		nextPageBtn: $("#next-page-button"),
		lastPageBtn: $("#last-page-button"),

		// meta
		totalMoviesTag: $("#total-movies-tag"),
		totalPageCountTag: $("#total-page-count-tag"),
		filtersList: $("#filters-list"),
	};

	// --- utils ---
	function getQueryParamOrDefault(param, defaultValue) {
		const urlSearchParams = new URL(window.location.href).searchParams;
		const value = urlSearchParams.get(param);
		return value === null || value === "" ? defaultValue : value;
	}

	function updateUrlParams(params) {
		const newParams = new URLSearchParams();
		$.each(params, function (key, value) {
			if (value !== null && value !== undefined) {
				newParams.set(key, value);
			} else {
				newParams.delete(key);
			}
		});
		window.history.replaceState(
			{},
			"",
			"./movies.html?" + newParams.toString(),
		);
	}

	// --- render movies ---
	function handleLoadingTopMovies(movies) {
		refs.moviesList.empty();

		if (!movies || movies.length === 0) {
			refs.moviesList.html("<p>No movies found</p>");
			return;
		}

		// Update total count
		const totalMoviesCount = movies[0].total_count;
		refs.totalMoviesTag.html(totalMoviesCount);

		// Update total page count
		const pageSize = refs.pageSizeSelect.val();
		const pageCount = Math.ceil(totalMoviesCount / pageSize);
		refs.totalPageCountTag.html(pageCount);

		const encodedReferrer = encodeURIComponent(window.location.href);

		movies.forEach(function (movie) {
			const movieId = movie.id;
			const cartAmount = Number.parseInt(movie.amount || "0");
			const cartInputElement = `
					<div class="flex items-center gap-4 ${cartAmount === 0 && "hidden"}" id="cart-element-${movieId}">
						<button 
							id="remove-cart-button-${movieId}" 
							data-movie-id="${movieId}" 
							class="hidden group-hover:block text-red-700 p-0.5 text-sm rounded-md hover:bg-red-50 transition-colors"
						>
							<i class="bi bi-trash"></i>
						</button>
						<div
							class="flex items-center gap-2 border border-border rounded-md overflow-clip"
						>
							<button 
								id="reduce-cart-button-${movieId}" 
								data-movie-id="${movieId}"
								class="border-r border-r-border px-2 hover:bg-neutral-100"
							>
								<i class="bi bi-dash"></i>
							</button>
							<p data-movie-id="${movieId}" id="cart-tag-${movieId}" class="mx-2 text-center">
								${cartAmount}
							</p>
							<button 
								id="increase-cart-button-${movieId}" 
								data-movie-id="${movieId}"
								class="border-l border-l-border px-2 hover:bg-neutral-100"
							>
								<i class="bi bi-plus"></i>
							</button>
						</div>
					</div>
				`;
			const addToCartButtonElement = `
				<button class="button-base ${cartAmount > 0 && "hidden"}" id="add-to-cart-button-${movieId}" data-movie-id="${movieId}">
					<i class="bi bi-cart"></i>
					Add to Cart
				</button>
			`;

			refs.moviesList.append(`
        <div class="movie-card card p-4 group">
          <div class="flex items-start justify-between gap-4">
            <div class="min-w-0 flex-1">
              <a href="./movie.html?movieId=${encodeURIComponent(movieId)}&referrer=${encodedReferrer}" class="block text-lg font-semibold text-foreground transition-colors hover:text-logo">${movie.title}</a>
              <p class="mt-1 text-sm text-muted-foreground">${escapeHTML(movie.year)} · Directed by ${escapeHTML(movie.director)}</p>
            </div>
            <div class="flex shrink-0 items-center gap-2">
              <i class="bi bi-star-fill text-yellow-500"></i>
              <span class="font-medium text-primary">${escapeHTML(movie.rating) || "N/A"}</span>
            </div>
          </div>
          <div class="mt-3 flex flex-wrap gap-1.5">
            ${movie.genre_list.map((g) => `<a href="./movies.html?genre=${encodeURIComponent(g.name)}" class="gray-capsule">${escapeHTML(g.name)}</a>`).join("")}
          </div>
					<div class="space-y-3">
							<div class="mt-3">
								<p class="text-xs text-muted-foreground">
									Starring
								</p>
								<div
									class="mt-1 flex flex-wrap gap-x-2 gap-y-1 text-sm comma-list"
								>
									${movie.star_list
										.map(
											(s) => `
												<a href="./star.html?starId=${s.id}&referrer=${encodedReferrer}" class="transition-colors hover:text-primary">${escapeHTML(s.name)}</a>
											`,
										)
										.join("")}
								</div>
							</div>

							<div class="flex flex-col sm:flex-row sm:items-center gap-3 justify-between">
								<span class="text-xl font-medium">$${Number.parseFloat(movie.price).toFixed(2)}</span>
								${cartInputElement}
								${addToCartButtonElement}
							</div>
						</div>
        </div>
      `);

			const $addToCartButton = $(`#add-to-cart-button-${movieId}`);
			const $cartElement = $(`#cart-element-${movieId}`);
			const $cartTag = $(`#cart-tag-${movieId}`);
			const $removeCartButton = $(`#remove-cart-button-${movieId}`);
			const $reduceCartButton = $(`#reduce-cart-button-${movieId}`);
			const $increaseCartButton = $(`#increase-cart-button-${movieId}`);


			// Add to cart handler
			$addToCartButton.on("click", function () {
				$.post("../api/cart", { movieId, amount: 1 })
					.done(function (data) {
						$cartTag.html(data.amount);
						$cartElement.removeClass("hidden");
						$cartElement.addClass("flex");

						$addToCartButton.removeClass("flex");
						$addToCartButton.addClass("hidden");
					});
			})

			// Remove from cart handler
			$removeCartButton.on("click", function () {
				$.post("../api/cart", { movieId, amount: 0 })
					.done(function (_) {
						$cartElement.addClass("hidden");
						$cartElement.removeClass("flex");

						$addToCartButton.removeClass("hidden");
						$addToCartButton.addClass("flex");
					})
			})

			// Reduce cart handler
			$reduceCartButton.on("click", function () {
				const amount = Number.parseInt($cartTag.html());
				if (amount > 1) {
					$.post("../api/cart", { movieId, amount: amount - 1 })
						.done(function (data) {
							$cartTag.html(data.amount);
						});
				}
			})

			// Increase cart handler
			$increaseCartButton.on("click", function () {
				const amount = Number.parseInt($cartTag.html());
				$.post("../api/cart", { movieId, amount: amount + 1 })
					.done(function (data) {
						$cartTag.html(data.amount);
					})
			})

		});
	}

	// --- render active filters ---
	function renderActiveFilters(params) {
		refs.filtersList.empty();

		// Show only filters that exist
		let filterKeys = [
			"title",
			"year",
			"director",
			"star",
			"genre",
			"title_start",
		];
		filterKeys = filterKeys.filter((k) => params[k]);
		if (filterKeys.length === 0) {
			refs.filtersSection.empty();
			return;
		}

		filterKeys.forEach((key) => {
			if (params[key]) {
				const displayName =
					key === "title_start"
						? "Title Starts with"
						: key.charAt(0).toUpperCase() + key.slice(1);
				const $filter = $(`
          <div class="gray-capsule gap-0.5" data-filter="${key}">
            <span>${displayName}: ${escapeHTML(params[key])}</span>
            <i class="bi bi-x text-muted-foreground hover:text-primary"></i>
          </div>
        `);
				refs.filtersList.append($filter);
			}
		});

		// Remove filter handler
		refs.filtersList.find(".bi-x").on("click", function () {
			const key = $(this).parent().data("filter");
			delete params[key];
			params.page_index = 0;
			updateUrlParams(params);
			renderActiveFilters(params);
			fetchMovies(params);
		});

		// Clear all
		refs.clearAllButton.on("click", function (e) {
			e.preventDefault();
			filterKeys.forEach((k) => delete params[k]);
			refs.filtersSection.empty();
			params.page_index = 0;
			updateUrlParams(params);
			fetchMovies(params);
		});
	}

	// --- fetch movies ---
	function fetchMovies(params) {
		const queryString = $.param(params);
		$.getJSON(`../api/movies?${queryString}`)
			.done(handleLoadingTopMovies)
			.fail(function (err) {
				console.error("Failed to fetch movies:", err);
			});
	}

	// --- main page load ---
	function handlePageLoad() {
		// --- get query params including filters ---
		let params = {
			sort_by: getQueryParamOrDefault("sort_by", "rating-dsc-title-asc"),
			page_size: parseInt(getQueryParamOrDefault("page_size", "10"), 10),
			page_index: parseInt(getQueryParamOrDefault("page_index", "0"), 10),
			year: getQueryParamOrDefault("year", null),
			director: getQueryParamOrDefault("director", null),
			star: getQueryParamOrDefault("star", null),
			genre: getQueryParamOrDefault("genre", null),
			title_start: getQueryParamOrDefault("title_start", null),
			fulltext: getQueryParamOrDefault("fulltext", null),
		};

		// --- sync UI ---
		refs.sortBySelect.val(params.sort_by);
		refs.pageSizeSelect.val(params.page_size);
		refs.pageNumberTag.text(params.page_index + 1);

		renderActiveFilters(params);
		fetchMovies(params);

		// --- event listeners ---
		refs.sortBySelect.on("change", function () {
			params.sort_by = $(this).val();
			params.page_index = 0;
			refs.pageNumberTag.html(1);

			updateUrlParams(params);
			fetchMovies(params);
		});

		refs.pageSizeSelect.on("change", function () {
			params.page_size = parseInt($(this).val(), 10);
			params.page_index = 0;
			refs.pageNumberTag.html(1);
			updateUrlParams(params);
			fetchMovies(params);
		});

		// Pagination buttons
		refs.firstPageBtn.on("click", function () {
			params.page_index = 0;
			refs.pageNumberTag.html(1);

			updateUrlParams(params);
			fetchMovies(params);
		});
		refs.prevPageBtn.on("click", function () {
			if (params.page_index > 0) {
				params.page_index -= 1;
				refs.pageNumberTag.html(params.page_index + 1);

				updateUrlParams(params);
				fetchMovies(params);
			}
		});

		refs.nextPageBtn.on("click", function () {
			const totalPageCount = parseInt(refs.totalPageCountTag.html());
			if (params.page_index < totalPageCount - 1) {
				params.page_index += 1;
				refs.pageNumberTag.html(params.page_index + 1);

				updateUrlParams(params);
				fetchMovies(params);
			}
		});

		refs.lastPageBtn.on("click", function () {
			const totalMoviesCount = parseInt(refs.totalMoviesTag.html());
			const pageSize = parseInt(refs.pageSizeSelect.val());
			params.page_index = Math.floor(totalMoviesCount / pageSize);

			refs.pageNumberTag.text(params.page_index + 1);
			updateUrlParams(params);
			fetchMovies(params);
		});
	}

	handlePageLoad();
});
