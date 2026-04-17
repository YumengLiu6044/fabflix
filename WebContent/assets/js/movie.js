import {insertHeader, escapeHTML} from './utils.js';

$(document).ready(function () {
	insertHeader();

	const movieTitle = $("#movie-title-tag");
	const movieYear = $("#movie-year-tag");
	const movieDirector = $("#movie-director-tag");
	const movieRating = $("#movie-rating-tag");
	const genreList = $("#genre-list");
	const starList = $("#star-list");
	const backButton = $("#back-button");
	const priceTag = $("#price-tag");

	// Insert href to back button
	const searchString = window.location.search;
	const urlParams = new URLSearchParams(searchString);
	const movieId = urlParams.get("movieId");
	const referrer = urlParams.get("referrer");
	if (referrer !== null && referrer.length > 0) {
		backButton.attr("href", referrer);
	}

	// Redirect on invalid parameter
	if (!movieId) {
		console.error(
			"Movie ID not found in URL parameters. Returning to home page.",
		);
		window.location.href = "./index.html";
	}

	function handleSingleMovie(resultData) {
		movieTitle.text(resultData.title);
		movieYear.text(resultData.year);
		movieDirector.text(resultData.director);
		movieRating.text(resultData.rating || "N/A");

		// Insert price
		const priceValue = Number.parseFloat(resultData.price || 0);
		priceTag.text(priceValue.toFixed(2));

		// Insert genres
		genreList.empty();
		(resultData.genre_list || []).map((genre) => {
			genreList.append(`
				<a
					href="./movies.html?genre=${genre.name}"
					class="gray-capsule w-fit"
				>
					${escapeHTML(genre.name)}
				</a>
			`);
		});

		// Insert stars
		starList.empty();
		(resultData.star_list || []).map((star) => {
			const initials = star.name
				.split(" ")
				.slice(0, 2)
				.map((word) => word[0].toUpperCase())
				.join("");

			starList.append(`
				<a href="./star.html?starId=${star.id}&referrer=${referrer ?? ""}">
					<div
						class="border-[0.5px] border-border hover:border-logo transition-colors hover:bg-blue-50 rounded-md p-3 flex items-center gap-3"
					>
						<div
							class="rounded-full bg-neutral-100 text-muted-foreground flex items-center justify-center"
							style="width: 40px; height: 40px"
						>
							${escapeHTML(initials)}
						</div>
						<span class="font-medium"
							>${escapeHTML(star.name)}</span>
					</div>
				</a>
			`);
		});

		// Handle cart
		const $addToCartButton = $(`#add-to-cart-button`);
		const $cartElement = $(`#cart-element`);
		const $cartTag = $(`#cart-tag`);
		const $removeCartButton = $(`#remove-cart-button`);
		const $reduceCartButton = $(`#reduce-cart-button`);
		const $increaseCartButton = $(`#increase-cart-button`);

		// Sync UI
		const cartAmount = Number.parseInt(resultData.amount || "0");
		if (cartAmount > 0) {
			$cartTag.html(cartAmount);
			$addToCartButton.removeClass("flex");
			$addToCartButton.addClass("hidden");

			$cartElement.removeClass("hidden");
			$cartElement.addClass("flex");
		}

		// Add to cart handler
		$addToCartButton.on("click", function () {
			$.post("../api/cart", { movieId, amount: 1 }).done(function (data) {
				$cartTag.html(data.amount);
				$cartElement.removeClass("hidden");
				$cartElement.addClass("flex");

				$addToCartButton.removeClass("flex");
				$addToCartButton.addClass("hidden");
			});
		});

		// Remove from cart handler
		$removeCartButton.on("click", function () {
			$.post("../api/cart", { movieId, amount: 0 }).done(function (_) {
				$cartElement.addClass("hidden");
				$cartElement.removeClass("flex");

				$addToCartButton.removeClass("hidden");
				$addToCartButton.addClass("flex");
			});
		});

		// Reduce cart handler
		$reduceCartButton.on("click", function () {
			const amount = Number.parseInt($cartTag.html());
			if (amount > 1) {
				$.post("../api/cart", { movieId, amount: amount - 1 }).done(
					function (data) {
						$cartTag.html(data.amount);
					},
				);
			}
		});

		// Increase cart handler
		$increaseCartButton.on("click", function () {
			const amount = Number.parseInt($cartTag.html());
			$.post("../api/cart", { movieId, amount: amount + 1 }).done(
				function (data) {
					$cartTag.html(data.amount);
				},
			);
		});
	}

	jQuery.ajax({
		dataType: "json",
		method: "GET",
		url: "../api/movie/" + movieId,
		success: (resultData) => handleSingleMovie(resultData),
	});
});
