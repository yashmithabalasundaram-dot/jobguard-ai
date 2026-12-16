from locust import HttpUser, task, between


class JobGuardVirtualUser(HttpUser):
    wait_time = between(1, 3)

    @task(3)
    def search_jobs(self):
        self.client.get("/jobs/search.php?limit=20")

    @task(1)
    def search_filtered(self):
        self.client.get("/jobs/search.php?q=Android&work_mode=Remote")
