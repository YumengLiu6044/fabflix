await import("https://cdnjs.cloudflare.com/ajax/libs/jquery.devbridge-autocomplete/1.4.11/jquery.autocomplete.min.js");

export function insertHeader() {
	$("body").prepend(`
		<header
			class="top-0 left-0 right-0 z-50 border-b border-border bg-background/80 backdrop-blur flex justify-center"
		>
			<div
				class="flex h-16 w-full max-w-6xl items-center justify-between px-4 md:px-8"
			>
				<a
					href="./index.html"
					class="flex items-center gap-3 text-xl cursor-pointer"
				>
					<i class="bi bi-film text-logo"></i>
					<p class="font-bold">Fabflix</p>
				</a>
				<nav class="flex items-center gap-3 md:gap-5 text-sm font-medium text-muted-foreground transition-colors">
					<form action="./movies.html" method="GET">
						<input
							class="card py-1.5 text-primary"
							id="search-bar"
							placeholder="Search"
							name="fulltext"
							required
						/>
					</form>
					<a
						class="hover:text-primary"
						href="./index.html"
					>
						Home
					</a>
					<a
						class="hover:text-primary"
						href="./movies.html"
					>
						Movies
					</a>
					<a
						class="hover:text-primary"
						href="./checkout.html"
					>
						<p class="text-sm font-medium">Checkout</p>
					</a>
				</nav>
			</div>
		</header>
  `);

	$("#search-bar").autocomplete({
		deferRequestBy: 300,
		minChars: 3,
		lookup: function (query, doneCallback) {
			console.log("autocomplete initiated")

			const cacheKey = `autocomplete-${encodeURIComponent(query)}`;
			const cachedResult = sessionStorage.getItem(cacheKey);

			if (cachedResult) {
				console.log("Fetched autocomplete result from cache");
				const cachedObj = JSON.parse(cachedResult);
				console.log(cachedObj.suggestions);
				return doneCallback(cachedObj);
			}

			jQuery.ajax({
				"method": "GET",
				"url": "../api/autocomplete?query=" + encodeURIComponent(query),
			}).then((response) => {
				console.log("Fetched autocomplete result from servlet");
				console.log(response.suggestions);
				sessionStorage.setItem(cacheKey, JSON.stringify(response));
				doneCallback(response);
			});
		},
		onSelect(suggestion) {
			window.location.replace(`./movie.html?movieId=${encodeURIComponent(suggestion.data)}`)
		}
	})
}

// Source - https://stackoverflow.com/a/6234804
// Posted by bjornd, modified by community. See post 'Timeline' for change history
// Retrieved 2026-02-07, License - CC BY-SA 4.0
export function escapeHTML(unsafe) {
	return String(unsafe)
		.replace(/&/g, "&amp;")
		.replace(/</g, "&lt;")
		.replace(/>/g, "&gt;")
		.replace(/"/g, "&quot;")
		.replace(/'/g, "&#039;");
}
