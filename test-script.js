import http from 'k6/http';
import { sleep } from 'k6';

export const options = {
    vus: 100, // Giả lập 100 người dùng gọi API cùng lúc
    duration: '30s', // Chạy liên tục trong 30 giây
};

export default function () {
    // Gọi API tìm kiếm với từ khóa "Test" 
    // Vì lúc nãy chúng ta tạo 5000 cuốn sách có tên "Test Book Title...", 
    // truy vấn này sẽ kéo lên một lượng lớn dữ liệu để test tải.
    http.get('http://localhost:8080/api/v1/books/search-by-title?title=Test');
    
    // Tạm nghỉ 1 giây giữa các request của mỗi user
    sleep(1);
}