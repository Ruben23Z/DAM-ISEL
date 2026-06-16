package tasks

import contributors.*
import retrofit2.Response

fun loadContributorsBlocking(service: GitHubService, req: RequestData) : List<User> {
    val repos = service
        .getOrgReposCall(req.org)
        .execute() //bloqueia a theread ate obter o http
        .also { logRepos(req, it) }
        .body() ?: emptyList()
    //no fim tem a lista de repos

    return repos.flatMap { repo ->
        service
            .getRepoContributorsCall(req.org, repo.name)
            .execute() //bloqueia a thread ate http
            .also { logUsers(repo, it) }
            .bodyList()// obtem e agrupa os users
    }.aggregate()
}

fun <T> Response<List<T>>.bodyList(): List<T> {
    return body() ?: emptyList()
}