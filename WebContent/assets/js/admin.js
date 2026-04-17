$(document).ready(function () {
	const addStarForm = $("#add-star-form");
	const addMovieForm = $("#add-movie-form");

	const dashboardSelect = $("#dashboard-select");
	const dashboardDiv = $(".dashboard-div");

	const viewSchemaCard = $("#view-schema-card");

	function fetchSchema() {
		$.get("../admin-api")
		.then((response) => {
			viewSchemaCard.empty();

			response = response || {};
			Object.entries(response).forEach(([tableName, columns])=> {
				columns = Array.isArray(columns) ? columns : [];

				const ele = `
					<div
						class="overflow-clip bg-white shadow-xs rounded-xl border border-border"
					>
						<div class="flex px-6 py-3 items-center gap-3">
							<div class="header-icon">
								<i class="bi bi-database"></i>
							</div>
							<div>
								<h2 class="lowercase font-medium">${tableName}</h2>
								<p
									class="lowercase text-sm font-light text-muted-foreground"
								>
									${columns.length} columns
								</p>
							</div>
						</div>
						<table
							class="overflow-x-auto w-full text-sm text-left rtl:text-right text-body"
						>
							<thead
								class="text-sm border-y border-border text-muted-foreground"
							>
								<tr class="flex">
									<th class="w-15 pl-6 py-3 font-normal uppercase">
										Key
									</th>
									<th class="flex-1 px-6 py-3 font-normal uppercase">
										Column Name
									</th>
									<th class="flex-1 px-6 py-3 font-normal uppercase">
										Type
									</th>
								</tr>
							</thead>
							<tbody>
								${
									columns.map((column) => `
										<tr
											class="w-full flex border-b border-border hover:bg-neutral-50 transition-colors"
										>
											<td
												class="w-15 pl-6 py-4 font-medium text-heading whitespace-nowrap"
											>
												${column.isPrimaryKey ? `<i class="bi bi-key text-logo"></i>` : ""}
												${column.isForeignKey ? `<i class="bi bi-link text-yellow-500"></i>` : ""}
											</td>
											<td class="flex-1 px-6 py-4">${column.name}</td>
											<td class="flex-1 px-6 py-4 text-muted-foreground">
												<span
													class="bg-neutral-100 px-3 py-0.5 rounded-2xl text-xs"
													>${column.type}</span
												>
											</td>
										</tr>
									`).join("\n")
								}
							</tbody>
						</table>
					</div>`
				viewSchemaCard.append(ele);
			})
		})
	}
	fetchSchema();

	function updateActiveDiv() {
		dashboardDiv.hide();
		const targetDiv = $(`#${dashboardSelect.val()}`);
		targetDiv.show();
	}

	updateActiveDiv();

	addStarForm.on("submit", (e) => {
		e.preventDefault();
		$.ajax({
			url: "../admin-api/add-star",
			method: "POST",
			data: addStarForm.serialize(),
			dataType: "json",
		})
			.done((data) => {
				toastr.success(`starId: ${data.newId}`, "Added New Star");
			})
			.fail((data) => {
				toastr.error(
					data.responseJSON.message,
					"Failed to add a new star",
				);
			})
			.always(() => addStarForm.trigger("reset"));
	});

	addMovieForm.on("submit", (e) => {
		e.preventDefault();
		$.ajax({
			url: "../admin-api/add-movie",
			method: "POST",
			data: addMovieForm.serialize(),
			dataType: "json",
		})
			.done((data) => {
				toastr.success(
					`
          <ul>
           <li>- movieId: ${data.movieId}</li>
           <li>- starId: ${data.starId}</li>
           <li>- genreId: ${data.genreId}</li>
          </ul>
          `,
					"Added New Movie",
				);
			})
			.fail((data) => {
				toastr.error(
					data.responseJSON.message,
					"Failed to add a new movie",
				);
			})
			.always(() => addMovieForm.trigger("reset"));
	});

	dashboardSelect.change(function (e) {
		e.preventDefault();
		updateActiveDiv();
	});
});
