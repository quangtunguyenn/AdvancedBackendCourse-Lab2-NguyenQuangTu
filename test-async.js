import http from "k6/http";

export const options = {
  vus: 100,
  duration: "15s",
};

export default function () {
  // Run 1: Test Synchronous (comment this line out for Run 2)
  // http.post('http://localhost:8080/api/v1/borrowing-records/notify-sync');

  // Run 2: Test Asynchronous (uncomment this line for Run 2)
  http.post("http://localhost:8080/api/v1/borrowing-records/notify-async");
}
